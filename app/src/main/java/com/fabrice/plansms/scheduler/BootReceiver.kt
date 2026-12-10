package com.fabrice.plansms.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.fabrice.plansms.data.AppDatabase
import com.fabrice.plansms.data.RepeatRule
import com.fabrice.plansms.logic.SmsRules
import com.fabrice.plansms.util.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Au démarrage du téléphone (ou après mise à jour de l'app) :
 * 1. Rattrapage : les one-shot dont l'heure est passée sont confiés à
 *    [SendSmsWorker] avec le drapeau `catchUp` — même moteur que l'envoi normal,
 *    donc mêmes règles (groupe, variables, canal, plage interdite, journal).
 * 2. Re-planification de tous les messages SCHEDULED, avec persistance de la
 *    prochaine occurrence.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        AppLogger.i("BootReceiver", "Démarrage reçu : $action")

        // goAsync : le processus peut être tué dès le retour de onReceive, ce qui
        // tronquait le rattrapage et la replanification sans trace.
        val pending = goAsync()
        val scope = CoroutineScope(Dispatchers.IO)
        scope.launch {
            try {
                val db = AppDatabase.get(context)
                val messages = db.scheduledMessageDao().getScheduled()
                val now = System.currentTimeMillis()
                var caughtUp = 0
                var rescheduled = 0

                for (msg in messages) {
                    val next = SmsRules.nextOccurrence(msg, now)
                    if (next != null) {
                        val target = SmsRules.applyNoSendRange(next, msg, now)
                        // Persister la cible : sinon l'accueil garde la date de
                        // création et le tri par targetDate reste faux.
                        db.scheduledMessageDao().update(msg.copy(targetDate = target))
                        SmsScheduler.schedule(context, msg.copy(targetDate = target), target)
                        rescheduled++
                    } else if (msg.repeatRule == RepeatRule.ONCE) {
                        // One-shot expiré pendant l'extinction : envoi de rattrapage
                        // par le worker, jamais directement (il gère les groupes,
                        // les variables {{…}}, le canal WhatsApp et la plage).
                        SmsScheduler.schedule(context, msg, now, catchUp = true)
                        caughtUp++
                    }
                }
                AppLogger.i("BootReceiver", "Rattrapage : $caughtUp confié(s) au worker, $rescheduled replanifié(s)")

                // Relais SMS : la file d'attente survit au redémarrage, on la reprend
                // et on réarme le réveil du prochain créneau.
                try {
                    com.fabrice.plansms.relay.SmsRelay.flush(context)
                    com.fabrice.plansms.relay.SmsRelay.scheduleDailyDigest(context)
                } catch (e: Exception) {
                    AppLogger.e("BootReceiver", "Reprise du relais SMS impossible", e)
                }
            } catch (e: Exception) {
                AppLogger.e("BootReceiver", "Rattrapage impossible", e)
            } finally {
                pending.finish()
            }
        }

        // Réarme le rappel 15h des RDV du lendemain (jours ouvrés)
        RdvReminder.schedule(context)

        // Icône d'état (répondeur / relais actifs)
        com.fabrice.plansms.util.ActiveStatusNotifier.refresh(context)

        // Demande automatique de numéro 48 h avant les RDV
        AskPhoneAhead.schedule(context)
    }
}
