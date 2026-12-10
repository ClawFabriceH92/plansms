package com.fabrice.plansms.scheduler

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.fabrice.plansms.data.AppDatabase
import com.fabrice.plansms.data.Channel
import com.fabrice.plansms.data.RepeatRule
import com.fabrice.plansms.data.SendLog
import com.fabrice.plansms.data.SmsStatus
import com.fabrice.plansms.logic.PhoneNumber
import com.fabrice.plansms.logic.SmsRules
import com.fabrice.plansms.util.AppLogger

/**
 * Worker d'envoi : moteur d'envoi unique de l'app (envoi programmé, rattrapage
 * après démarrage et alarme exacte passent tous par ici).
 * - one-shot : marque SENT / FAILED (brouillon conservé, 2 tentatives)
 * - récurrent : marque envoyé, persiste la prochaine occurrence et la planifie
 * - canal WHATSAPP : notification semi-auto (ouverture WhatsApp pré-remplie)
 * - groupe : envoi aux membres ; les destinataires déjà servis sont ignorés
 */
class SendSmsWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        const val KEY_SCHEDULED_ID = "scheduledId"

        /** true = envoi de rattrapage après un redémarrage (libellé de log dédié). */
        const val KEY_CATCH_UP = "catchUp"

        /** Nombre total de tentatives (1 envoi + 2 reprises). */
        private const val MAX_ATTEMPTS = 3

        /**
         * Marge avant l'heure cible : une exécution déclenchée plus tôt que ça
         * n'est pas due (l'alarme exacte et le worker planifié peuvent tous
         * deux se déclencher à la même heure).
         */
        private const val EARLY_TOLERANCE_MS = 60_000L
    }

    override suspend fun doWork(): Result {
        val id = inputData.getLong(KEY_SCHEDULED_ID, -1L)
        if (id <= 0) return Result.failure()
        val catchUp = inputData.getBoolean(KEY_CATCH_UP, false)
        val db = AppDatabase.get(applicationContext)
        val msg = db.scheduledMessageDao().getById(id) ?: return Result.success()

        // Garde d'idempotence : ne pas renvoyer une occurrence déjà traitée
        // (statut changé) ni une occurrence encore à venir (double
        // déclenchement alarme + WorkManager).
        if (msg.status != SmsStatus.SCHEDULED) {
            AppLogger.i("SendSmsWorker", "SMS #$id ignoré (statut ${msg.status})")
            return Result.success()
        }
        val now = System.currentTimeMillis()
        if (now < msg.targetDate - EARLY_TOLERANCE_MS) {
            AppLogger.i("SendSmsWorker", "SMS #$id ignoré (occurrence à venir)")
            return Result.success()
        }

        // Rattrapage : une occurrence manquée pendant l'extinction ne doit pas
        // partir pendant la plage d'envoi interdite ; on la décale à la fin de
        // la plage, comme le ferait la programmation normale.
        if (catchUp) {
            val deferred = SmsRules.applyNoSendRange(now, msg, now)
            if (deferred > now) {
                db.scheduledMessageDao().update(msg.copy(targetDate = deferred))
                SmsScheduler.schedule(applicationContext, msg.copy(targetDate = deferred), deferred, catchUp = true)
                AppLogger.i("SendSmsWorker", "Rattrapage SMS #$id décalé à $deferred (plage interdite)")
                return Result.success()
            }
        }

        // Déterminer les destinataires (numéro direct ou membres du groupe)
        val recipients: List<Pair<String, String>> = if (msg.groupId > 0) {
            db.groupMemberDao().getMembers(msg.groupId).map { it.phone to it.name }
        } else {
            listOf(msg.phone to "")
        }
        if (recipients.isEmpty()) {
            db.scheduledMessageDao().update(msg.copy(status = SmsStatus.FAILED, lastError = "Groupe vide"))
            return Result.success()
        }

        // Ne pas réexpédier à un destinataire déjà servi pour cette occurrence :
        // sinon un seul numéro invalide dans un groupe suffit à renvoyer, et
        // facturer, le message à tous les autres à chaque tentative.
        val served = db.sendLogDao().phonesServedSince(msg.id, msg.targetDate)
            .map { PhoneNumber.matchKey(it) }
            .toSet()
        val pending = recipients.filterNot { PhoneNumber.matchKey(it.first) in served }

        var allOk = true
        var firstError = ""
        val successStatus = if (catchUp) "RATTRAPAGE" else "SENT"

        for ((phone, name) in pending) {
            val text = SmsRules.resolveTemplate(msg.text, name.ifBlank { phone }, now)
            when (msg.channel) {
                Channel.SMS -> {
                    val error = SmsSender.send(applicationContext, phone, text)
                    if (error == null) {
                        db.sendLogDao().insert(
                            SendLog(scheduledId = msg.id, phone = phone, textPreview = text.take(80), status = successStatus, sentAt = now)
                        )
                    } else {
                        allOk = false
                        if (firstError.isEmpty()) firstError = error
                        db.sendLogDao().insert(
                            SendLog(scheduledId = msg.id, phone = phone, textPreview = text.take(80), status = "FAILED", error = error, sentAt = now)
                        )
                    }
                }
                Channel.WHATSAPP -> {
                    WhatsAppSender.notify(applicationContext, msg.id, phone, text)
                    db.sendLogDao().insert(
                        SendLog(scheduledId = msg.id, phone = phone, textPreview = text.take(80), status = "WHATSAPP", sentAt = now)
                    )
                    AppLogger.i("SendSmsWorker", "WhatsApp notifié → $phone")
                }
            }
        }

        return if (msg.channel == Channel.WHATSAPP || allOk) {
            if (msg.repeatRule == RepeatRule.ONCE) {
                db.scheduledMessageDao().update(msg.copy(status = SmsStatus.SENT))
            } else {
                val next = SmsRules.nextOccurrence(msg, now)?.let { SmsRules.applyNoSendRange(it, msg, now) }
                if (next != null) {
                    // Persister la prochaine occurrence dans la même écriture que
                    // le statut : sinon l'accueil affiche la date de création, le
                    // tri par targetDate est faux et la replanification finit par
                    // abandonner au bout de 400 jours.
                    db.scheduledMessageDao().update(msg.copy(status = SmsStatus.SCHEDULED, targetDate = next))
                    SmsScheduler.schedule(applicationContext, msg.copy(targetDate = next), next)
                    AppLogger.i("SendSmsWorker", "Prochaine occurrence $next")
                } else {
                    db.scheduledMessageDao().update(msg.copy(status = SmsStatus.SCHEDULED))
                }
            }
            Result.success()
        } else {
            // Échec : WorkManager espace les reprises (30 s, 60 s…). On ne
            // ré-enfile pas un nouveau worker avec REPLACE, ce qui annulerait
            // celui en cours d'exécution et pouvait laisser un statut incohérent.
            db.scheduledMessageDao().update(msg.copy(lastError = firstError))
            if (runAttemptCount + 1 < MAX_ATTEMPTS) {
                AppLogger.w("SendSmsWorker", "SMS #${msg.id} échec (tentative ${runAttemptCount + 1}) : $firstError")
                Result.retry()
            } else {
                db.scheduledMessageDao().update(msg.copy(status = SmsStatus.FAILED, lastError = firstError))
                AppLogger.e("SendSmsWorker", "SMS #${msg.id} définitivement en échec : $firstError")
                Result.success()
            }
        }
    }
}
