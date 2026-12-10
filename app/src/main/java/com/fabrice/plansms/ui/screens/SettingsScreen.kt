package com.fabrice.plansms.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabrice.plansms.ui.PlanSmsViewModel
import com.fabrice.plansms.ui.theme.Success
import com.fabrice.plansms.util.AppLogger
import com.fabrice.plansms.BuildConfig

@Composable
fun SettingsScreen(
    vm: PlanSmsViewModel,
    onShowHelp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showPinDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showAutoReply by remember { mutableStateOf(false) }
    var showTemplates by remember { mutableStateOf(false) }
    var showStorage by remember { mutableStateOf(false) }
    var showDiagnostic by remember { mutableStateOf(false) }
    var showRelay by remember { mutableStateOf(false) }
    var showCalendars by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var autoUpdate by remember { mutableStateOf(vm.isAutoUpdateEnabled()) }
    var phoneStateGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val phoneStateLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> phoneStateGranted = granted }

    if (showAutoReply) {
        AutoReplyScreen(vm, onBack = { showAutoReply = false })
        return
    }

    if (showTemplates) {
        TemplatesScreen(vm, onBack = { showTemplates = false }, modifier = modifier)
        return
    }

    if (showStorage) {
        StorageScreen(onBack = { showStorage = false }, modifier = modifier)
        return
    }

    if (showDiagnostic) {
        DiagnosticScreen(onBack = { showDiagnostic = false }, modifier = modifier)
        return
    }

    if (showRelay) {
        RelayScreen(onBack = { showRelay = false }, modifier = modifier)
        return
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(14.dp)) {
                Text("Auto-réponse", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    if (state.autoReply?.enabled == true) "Activée — ${if (state.autoReply?.mode == "ONLY") "uniquement" else "tous sauf"} ${state.autoReply?.numbers ?: ""}"
                    else "Répond automatiquement aux SMS reçus (tous sauf… / uniquement…)",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { showAutoReply = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Configurer l'auto-réponse")
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(14.dp)) {
                Text("Modèles de messages", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${state.templates.size} modèle(s). Crée, modifie ou supprime les modèles utilisés partout : SMS programmés et SMS aux appelants. Variables : {{prenom}}, {{nom}}, {{date}}, {{heure}}.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { showTemplates = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Gérer les modèles")
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(14.dp)) {
                Text("Calendrier", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Vérifie tes calendriers (dont Outlook) et masque ceux à ignorer dans PlanSMS (RDV de demain, sélecteur d'agenda).",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        vm.loadCalendars()
                        showCalendars = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Voir / masquer les calendriers") }
                Spacer(Modifier.height(10.dp))
                var rdvReminder by remember {
                    mutableStateOf(com.fabrice.plansms.data.CalendarPrefs.reminderEnabled(context))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Rappel à 15h (jours ouvrés)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Notification à 15h s'il y a des RDV le lendemain avec participant — le vendredi pour lundi. Jamais le week-end.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Switch(checked = rdvReminder, onCheckedChange = {
                        rdvReminder = it
                        com.fabrice.plansms.data.CalendarPrefs.setReminderEnabled(context, it)
                        com.fabrice.plansms.scheduler.RdvReminder.schedule(context)
                    })
                }
                Spacer(Modifier.height(10.dp))
                var autoAsk by remember {
                    mutableStateOf(com.fabrice.plansms.scheduler.AskPhoneAhead.enabled(context))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Demande automatique du numéro (48 h avant)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "Si le participant d'un RDV des 48 prochaines heures n'a aucun " +
                                "numéro dans les contacts, il reçoit automatiquement l'email " +
                                "« pourriez-vous me communiquer votre portable ? » (modèle de " +
                                "l'écran RDV). Un seul email par RDV, jamais deux fois la même " +
                                "adresse en 7 jours. Tracé dans Journal → Envois.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (!com.fabrice.plansms.relay.RelayMailer.isConfigured(context)) {
                            Text(
                                "⚠️ Compte SMTP non configuré (Réglages → Stockage) : rien ne partira.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    Switch(checked = autoAsk, onCheckedChange = {
                        autoAsk = it
                        com.fabrice.plansms.scheduler.AskPhoneAhead.setEnabled(context, it)
                        if (it) com.fabrice.plansms.scheduler.AskPhoneAhead.schedule(context)
                    })
                }
                Spacer(Modifier.height(10.dp))
                var autoConfirm by remember {
                    mutableStateOf(com.fabrice.plansms.scheduler.AutoConfirm.enabled(context))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Envoi automatique des confirmations (15h)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "À 15h la veille (jours ouvrés), les RDV dont le numéro est écrit " +
                                "dans l'événement (titre, lieu, description) reçoivent le SMS de " +
                                "confirmation SANS validation — c'est toi qui as saisi ce numéro. " +
                                "Les RDV liés à un contact ou à un rapprochement restent en " +
                                "validation manuelle dans l'écran RDV. Un seul envoi par RDV, " +
                                "jamais le week-end, tracé dans Journal → Envois.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Switch(checked = autoConfirm, onCheckedChange = {
                        autoConfirm = it
                        com.fabrice.plansms.scheduler.AutoConfirm.setEnabled(context, it)
                        com.fabrice.plansms.scheduler.RdvReminder.schedule(context)
                    })
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(14.dp)) {
                Text("Mise à jour", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Vérifier les mises à jour au lancement", style = MaterialTheme.typography.titleMedium)
                        Text("Version actuelle : ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = autoUpdate, onCheckedChange = {
                        autoUpdate = it
                        vm.setAutoUpdateEnabled(it)
                    })
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { vm.checkForUpdate() }, modifier = Modifier.weight(1f)) { Text("Vérifier") }
                    if (state.updateInfo == "dispo") {
                        Button(onClick = { vm.downloadUpdate() }, modifier = Modifier.weight(1f)) { Text("Télécharger v${state.updateVersion}") }
                    }
                }
                when (state.updateInfo) {
                    "a_jour" -> Text("✅ À jour (v${BuildConfig.VERSION_NAME})", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                    "dispo" -> Text("Version ${state.updateVersion} disponible", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                    "telechargement" -> Text("Téléchargement en cours… (progression dans la barre de notification)", style = MaterialTheme.typography.bodyMedium)
                    "erreur" -> Text("⚠️ ${state.updateError}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    else -> {}
                }
                if (!vm.canInstallUnknownApps()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "⚠️ Installation d'apps inconnues NON autorisée pour PlanSMS — les mises à jour ne peuvent pas s'installer.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            val intent = android.content.Intent(
                                android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                android.net.Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Autoriser l'installation") }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(14.dp)) {
                Text("Transcription audio → texte", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Transcrit les enregistrements et les messages vocaux importés.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
                var trMode by remember {
                    mutableStateOf(com.fabrice.plansms.data.TranscriptionPrefs.mode(context))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        com.fabrice.plansms.data.TranscriptionPrefs.MODE_DEVICE to "📱 Sur le téléphone",
                        com.fabrice.plansms.data.TranscriptionPrefs.MODE_SERVER to "🖥 Serveur"
                    ).forEach { (value, label) ->
                        FilterChip(
                            selected = trMode == value,
                            onClick = {
                                trMode = value
                                com.fabrice.plansms.data.TranscriptionPrefs.setMode(context, value)
                            },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))

                if (trMode == com.fabrice.plansms.data.TranscriptionPrefs.MODE_DEVICE) {
                    val deviceOk = com.fabrice.plansms.data.OnDeviceTranscriber.isSupported(context)
                    Text(
                        "Le moteur vocal hors ligne d'Android transcrit le fichier directement " +
                            "sur l'appareil : aucune connexion, rien qui sorte du téléphone.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (deviceOk) "✅ Moteur hors ligne disponible — bouton « 📝 Transcrire » actif."
                        else "⚠️ " + com.fabrice.plansms.data.OnDeviceTranscriber.unsupportedReason(context),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (deviceOk) Success else MaterialTheme.colorScheme.error
                    )
                    if (!deviceOk) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                try {
                                    context.startActivity(
                                        android.content.Intent("com.android.settings.TTS_SETTINGS")
                                    )
                                } catch (_: Exception) {
                                    context.startActivity(
                                        android.content.Intent(android.provider.Settings.ACTION_SETTINGS)
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Ouvrir les réglages vocaux Android") }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Qualité correcte sur une voix claire ; un message bruité ou très rapide " +
                            "peut être partiellement reconnu. Bascule sur « Serveur » (Whisper) " +
                            "pour une transcription nettement plus fidèle.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (trMode == com.fabrice.plansms.data.TranscriptionPrefs.MODE_SERVER) {
                Text(
                    "Serveur exposant l'API compatible OpenAI /v1/audio/transcriptions — " +
                        "whisper.cpp, faster-whisper… Sur ton propre réseau, les enregistrements " +
                        "n'en sortent jamais.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
                var trUrl by remember {
                    mutableStateOf(com.fabrice.plansms.data.TranscriptionPrefs.serverUrl(context))
                }
                var trModel by remember {
                    mutableStateOf(com.fabrice.plansms.data.TranscriptionPrefs.model(context))
                }
                var trKey by remember {
                    mutableStateOf(com.fabrice.plansms.data.TranscriptionPrefs.apiKey(context))
                }
                OutlinedTextField(
                    value = trUrl,
                    onValueChange = {
                        trUrl = it
                        com.fabrice.plansms.data.TranscriptionPrefs.setServerUrl(context, it)
                    },
                    label = { Text("Serveur (ex. http://192.168.0.162:8080)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = trModel,
                    onValueChange = {
                        trModel = it
                        com.fabrice.plansms.data.TranscriptionPrefs.setModel(context, it)
                    },
                    label = { Text("Modèle (whisper-1, large-v3…)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = trKey,
                    onValueChange = {
                        trKey = it
                        com.fabrice.plansms.data.TranscriptionPrefs.setApiKey(context, it)
                    },
                    label = { Text("Clé API (inutile en local)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (trUrl.isBlank())
                        "Non configuré : le bouton « Transcrire » n'apparaît pas dans Journal → Audio."
                    else "✅ Configuré — bouton « 📝 Transcrire » disponible sur chaque enregistrement.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (trUrl.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else Success
                )
                }

                Spacer(Modifier.height(14.dp))
                Text("Lexique de correction", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Aucun moteur vocal ne connaît « liasse fiscale » ni le nom de tes " +
                        "clients : il écrit ce qui sonne pareil. Les termes ci-dessous sont " +
                        "rétablis automatiquement après chaque transcription, et les " +
                        "corrections appliquées te sont affichées. Un terme par ligne.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                var glossary by remember {
                    mutableStateOf(com.fabrice.plansms.data.TranscriptionPrefs.glossary(context))
                }
                OutlinedTextField(
                    value = glossary,
                    onValueChange = {
                        glossary = it
                        com.fabrice.plansms.data.TranscriptionPrefs.setGlossary(context, it)
                    },
                    label = { Text("Un terme ou une expression par ligne") },
                    minLines = 4,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Prudence voulue : une expression de plusieurs mots est corrigée " +
                        "largement, un mot isolé seulement s'il fait 6 lettres ou plus et " +
                        "ne diffère que d'une lettre — pour ne jamais changer « prévision » " +
                        "en « provision ».",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        glossary = com.fabrice.plansms.data.TranscriptionPrefs.DEFAULT_GLOSSARY
                        com.fabrice.plansms.data.TranscriptionPrefs.setGlossary(context, glossary)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Rétablir le lexique par défaut") }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(14.dp)) {
                Text("Relais SMS", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Transfère automatiquement les SMS reçus sur ce téléphone vers " +
                        "d'autres numéros et/ou des adresses email, pendant les plages " +
                        "que tu définis. Hors plage, les messages attendent en file et " +
                        "partent au créneau suivant.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (com.fabrice.plansms.relay.RelayPrefs.enabled(context))
                        "✅ Relais en service"
                    else "Relais à l'arrêt",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (com.fabrice.plansms.relay.RelayPrefs.enabled(context)) Success
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { showRelay = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Configurer le relais SMS")
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(14.dp)) {
                Text("Blocage par préfixe (appels + SMS)", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                var blockEnabled by remember {
                    mutableStateOf(com.fabrice.plansms.screening.CallBlocker.enabled(context))
                }
                var blockSms by remember {
                    mutableStateOf(com.fabrice.plansms.screening.CallBlocker.smsEnabled(context))
                }
                var blockRole by remember {
                    mutableStateOf(com.fabrice.plansms.screening.CallBlocker.hasRole(context))
                }
                var blockPrefixes by remember {
                    mutableStateOf(com.fabrice.plansms.screening.CallBlocker.prefixesRaw(context))
                }
                val roleLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult()
                ) { blockRole = com.fabrice.plansms.screening.CallBlocker.hasRole(context) }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Rejeter les appels et masquer les SMS des numéros dont les 3-4 " +
                                "premiers chiffres figurent ci-dessous. Le 0162 (pré-rempli) est " +
                                "un préfixe que l'ARCEP réserve aux plateformes de démarchage : " +
                                "aucun client n'appelle depuis ce préfixe. Chaque blocage est " +
                                "tracé dans Journal → Envois.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Switch(checked = blockEnabled, onCheckedChange = {
                        blockEnabled = it
                        com.fabrice.plansms.screening.CallBlocker.setEnabled(context, it)
                    })
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Bloquer aussi les SMS", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Le SMS n'est ni relayé ni auto-répondu, et sa notification est " +
                                "retirée de la barre d'état (accès aux notifications requis). Il " +
                                "reste dans ton application de messagerie : seul le rôle d'app SMS " +
                                "par défaut permettrait de l'y supprimer.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(checked = blockSms, onCheckedChange = {
                        blockSms = it
                        com.fabrice.plansms.screening.CallBlocker.setSmsEnabled(context, it)
                    })
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (blockRole)
                        "✅ PlanSMS est l'application de filtrage d'appels — le blocage est opérationnel."
                    else
                        "⚠️ Android exige que PlanSMS soit l'application de filtrage d'appels " +
                            "(rôle « identification et anti-spam ») pour pouvoir rejeter un appel.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (blockRole) Success else MaterialTheme.colorScheme.error
                )
                if (!blockRole) {
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = {
                            try {
                                val rm = context.getSystemService(android.app.role.RoleManager::class.java)
                                if (rm != null) {
                                    roleLauncher.launch(
                                        rm.createRequestRoleIntent(android.app.role.RoleManager.ROLE_CALL_SCREENING)
                                    )
                                }
                            } catch (e: Exception) {
                                AppLogger.e("Settings", "Demande du rôle de filtrage impossible", e)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Devenir l'app de filtrage d'appels") }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = blockPrefixes,
                    onValueChange = {
                        blockPrefixes = it
                        com.fabrice.plansms.screening.CallBlocker.setPrefixesRaw(context, it)
                    },
                    label = { Text("Préfixes bloqués (un par ligne : 0162, +33162…)") },
                    minLines = 1,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        val current = com.fabrice.plansms.screening.CallBlocker.prefixes(context)
                        val merged = (current + com.fabrice.plansms.screening.CallBlocker.ARCEP_PREFIXES)
                            .distinct().joinToString("\n")
                        blockPrefixes = merged
                        com.fabrice.plansms.screening.CallBlocker.setPrefixesRaw(context, merged)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Ajouter les 12 préfixes démarchage officiels (ARCEP)") }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Un préfixe doit faire au moins 3 chiffres, 4 recommandés : « 0162 » bloque " +
                        "01 62 xx xx xx, « +33 1 62 » aussi. Impossible de bloquer tous les 06 " +
                        "par erreur. Ces numéros ne déclenchent ni relais, ni auto-réponse.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(14.dp)) {
                Text("Messages RCS / chat", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Les messages « chat RCS » de Google Messages sont chiffrés de bout en bout et " +
                        "ne figurent pas dans la base SMS d'Android : aucune app ne peut les lire. " +
                        "PlanSMS peut toutefois relever leur ARRIVÉE via les notifications, pour savoir " +
                        "qu'un correspondant a écrit depuis son appel manqué.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
                var notifCapture by remember {
                    mutableStateOf(com.fabrice.plansms.notif.NotifPrefs.captureEnabled(context))
                }
                var notifAccess by remember {
                    mutableStateOf(com.fabrice.plansms.notif.MessageNotificationListener.isEnabled(context))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Capture des messages RCS", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Seuls l'expéditeur et l'heure sont conservés, en local. Ne fonctionne " +
                                "que pour les messages reçus APRÈS activation.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Switch(checked = notifCapture, onCheckedChange = {
                        notifCapture = it
                        com.fabrice.plansms.notif.NotifPrefs.setCaptureEnabled(context, it)
                    })
                }
                if (notifCapture) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (notifAccess) "✅ Accès aux notifications accordé."
                        else "⚠️ Accès aux notifications requis — sans lui, rien n'est capté.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (notifAccess) Success else MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = {
                            context.startActivity(
                                android.content.Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
                            )
                            notifAccess = com.fabrice.plansms.notif.MessageNotificationListener.isEnabled(context)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (notifAccess) "Gérer l'accès aux notifications" else "Autoriser l'accès aux notifications") }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(14.dp)) {
                Text("Enregistrement audio", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "L'enregistreur est dans Journal → 🎙 Audio. Il capte par le micro : mets l'appel " +
                        "(téléphone, WhatsApp, Teams, Meet…) en haut-parleur pour enregistrer les deux voix.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
                var overlayButton by remember {
                    mutableStateOf(com.fabrice.plansms.recorder.RecorderPrefs.overlayButton(context))
                }
                var overlayAllowed by remember {
                    mutableStateOf(com.fabrice.plansms.recorder.CallOverlay.isAllowed(context))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Bouton flottant pendant l'appel", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Un bouton « ⏺ Enregistrer » s'affiche par-dessus l'écran d'appel (téléphone, WhatsApp, Teams…). Déplaçable au doigt.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Switch(checked = overlayButton, onCheckedChange = {
                        overlayButton = it
                        com.fabrice.plansms.recorder.RecorderPrefs.setOverlayButton(context, it)
                        if (it && !phoneStateGranted) {
                            phoneStateLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                        }
                    })
                }
                if (overlayButton && !overlayAllowed) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "⚠️ Autorisation « Afficher par-dessus les autres applications » requise.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = {
                            context.startActivity(
                                android.content.Intent(
                                    android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    android.net.Uri.parse("package:" + context.packageName)
                                )
                            )
                            overlayAllowed = com.fabrice.plansms.recorder.CallOverlay.isAllowed(context)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Autoriser l'affichage par-dessus") }
                }

                Spacer(Modifier.height(10.dp))
                var promptOnCall by remember {
                    mutableStateOf(com.fabrice.plansms.recorder.RecorderPrefs.promptOnCall(context))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Notification pendant un appel", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Notification « Enregistrer ? » au décrochage — à dérouler depuis le haut de l'écran. Rien ne se lance sans ton action.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Switch(checked = promptOnCall, onCheckedChange = {
                        promptOnCall = it
                        com.fabrice.plansms.recorder.RecorderPrefs.setPromptOnCall(context, it)
                        if (!it) com.fabrice.plansms.recorder.CallPromptReceiver.cancel(context)
                        if (it && !phoneStateGranted) {
                            phoneStateLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                        }
                    })
                }
                if ((promptOnCall || overlayButton) && !phoneStateGranted) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "⚠️ Autorisation « Téléphone » requise pour détecter les appels.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = { phoneStateLauncher.launch(Manifest.permission.READ_PHONE_STATE) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Autoriser l'accès au téléphone") }
                }
                Spacer(Modifier.height(10.dp))
                var lockAudio by remember {
                    mutableStateOf(com.fabrice.plansms.recorder.RecorderPrefs.lockRecordings(context))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Protéger l'onglet Audio", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Empreinte / visage (ou PIN) exigé pour ouvrir la liste des enregistrements.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Switch(checked = lockAudio, onCheckedChange = { on ->
                        // Sans empreinte ni PIN, le verrou n'aurait aucune clé
                        // (l'ancien repli sur 0000 rendait l'onglet lisible par
                        // n'importe qui) : on refuse l'activation.
                        if (on && !com.fabrice.plansms.security.BiometricAuth.isAvailable(context) &&
                            !com.fabrice.plansms.security.PinManager.isEnabled(context)
                        ) {
                            message = "Définis d'abord un PIN (ou une empreinte) : sans clé, protéger l'onglet Audio serait inutile."
                        } else {
                            lockAudio = on
                            com.fabrice.plansms.recorder.RecorderPrefs.setLockRecordings(context, on)
                        }
                    })
                }
                if (lockAudio &&
                    !com.fabrice.plansms.security.BiometricAuth.isAvailable(context) &&
                    !state.pinEnabled
                ) {
                    Text(
                        "⚠️ Aucune biométrie configurée et PIN désactivé : active le PIN ci-dessous, sinon l'onglet restera inaccessible.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Destination actuelle : " + com.fabrice.plansms.data.StoragePrefs.label(context),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = { showStorage = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Choisir le stockage (dossier, cloud, FTP, email)")
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "⚠️ Préviens toujours ton interlocuteur : enregistrer à son insu est sanctionné (art. 226-1 du Code pénal).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(14.dp)) {
                Text("Sécurité", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Verrouillage PIN", style = MaterialTheme.typography.titleMedium)
                        Text("PIN 4 chiffres au lancement", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(
                        checked = state.pinEnabled,
                        onCheckedChange = { on ->
                            if (on) showPinDialog = true
                            else vm.disablePin()
                        }
                    )
                }
                val bioAvailable = com.fabrice.plansms.security.BiometricAuth.isAvailable(context)
                Spacer(Modifier.height(8.dp))
                var bio by remember {
                    mutableStateOf(com.fabrice.plansms.security.PinManager.isBiometricEnabled(context))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Empreinte / visage", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (bioAvailable) "Déverrouiller sans saisir le PIN."
                            else "Aucune empreinte ou reconnaissance faciale configurée sur ce téléphone.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Switch(
                        checked = bio && bioAvailable,
                        enabled = bioAvailable,
                        onCheckedChange = {
                            bio = it
                            com.fabrice.plansms.security.PinManager.setBiometricEnabled(context, it)
                        }
                    )
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(14.dp)) {
                Text("Données", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = {
                        vm.export()
                        showExportDialog = true
                    }, modifier = Modifier.weight(1f)) { Text("Exporter JSON") }
                    OutlinedButton(onClick = { showImportDialog = true }, modifier = Modifier.weight(1f)) { Text("Importer") }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(14.dp)) {
                Text("Aide", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onShowHelp, modifier = Modifier.fillMaxWidth()) {
                    Text("Exemples & tutoriel")
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(14.dp)) {
                Text("À propos", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text("PlanSMS v${BuildConfig.VERSION_NAME} — programmation de SMS fiable", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { showDiagnostic = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Diagnostic appels / SMS")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = {
                    val logFile = AppLogger.saveToFile(context)
                    val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clip.setPrimaryClip(ClipData.newPlainText("log", AppLogger.getLogText()))
                    message = "Log copié dans le presse-papiers (${logFile.name})"
                }) { Text("Copier le journal d'activité") }
            }
        }

        if (message.isNotEmpty()) {
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
        }
    }

    if (showPinDialog) {
        PinSetupDialog(
            onConfirm = { pin -> vm.enablePin(pin); showPinDialog = false },
            onDismiss = { showPinDialog = false }
        )
    }

    if (showExportDialog && state.exportText.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Export JSON") },
            text = {
                Column {
                    Text("Sauvegarde de ${state.messages.size} message(s) et ${state.templates.size} modèle(s). Copie le contenu et stocke-le ailleurs.")
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.exportText.take(2000),
                        onValueChange = {},
                        readOnly = true,
                        minLines = 6
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clip.setPrimaryClip(ClipData.newPlainText("plansms-export", state.exportText))
                    showExportDialog = false
                }) { Text("Copier tout") }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) { Text("Fermer") }
            }
        )
    }

    if (showImportDialog) {
        ImportDialog(
            onConfirm = { json ->
                val ok = vm.import(json)
                message = if (ok) "Import réussi" else "JSON invalide"
                showImportDialog = false
            },
            onDismiss = { showImportDialog = false }
        )
    }

    if (showCalendars) {
        CalendarDiagnosticDialog(
            vm = vm,
            onDismiss = { showCalendars = false }
        )
    }
}

@Composable
private fun CalendarDiagnosticDialog(vm: PlanSmsViewModel, onDismiss: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val cals = state.calendars
    val context = LocalContext.current
    var hiddenIds by remember {
        mutableStateOf(com.fabrice.plansms.data.CalendarPrefs.hiddenIds(context))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Calendriers") },
        text = {
            when {
                cals == null -> Text("Chargement…")
                cals.isEmpty() -> Column {
                    Text("⚠️ Aucun calendrier trouvé sur le téléphone.")
                    Spacer(Modifier.height(4.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Vérifie : 1) la permission Calendrier est accordée à PlanSMS (Réglages Android → Applications → PlanSMS), 2) un compte calendrier existe dans l'app Calendrier du téléphone.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                else -> {
                    val totalEvents = state.calendarCounts.values.sum()
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.height(320.dp)) {
                        items(cals, key = { it.displayName + it.accountName }) { c ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier.size(14.dp).background(Color(c.color), RoundedCornerShape(4.dp))
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(c.displayName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${c.accountName} · ${c.accountType}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            "${state.calendarCounts[c.id] ?: 0} évén.\n(30 j)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if ((state.calendarCounts[c.id] ?: 0) > 0) Success else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Switch(
                                            checked = c.id !in hiddenIds,
                                            onCheckedChange = { on ->
                                                com.fabrice.plansms.data.CalendarPrefs.setHidden(context, c.id, !on)
                                                hiddenIds = com.fabrice.plansms.data.CalendarPrefs.hiddenIds(context)
                                            }
                                        )
                                        Text(
                                            if (c.id in hiddenIds) "masqué (PlanSMS)"
                                            else if (c.visible) "utilisé" else "masqué (téléphone)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (c.id in hiddenIds || !c.visible) MaterialTheme.colorScheme.error
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                if (totalEvents > 0)
                                    "✅ $totalEvents événement(s) lisibles sur 30 jours — la lecture fonctionne."
                                else
                                    "⚠️ 0 événement lisible : soit tes RDV ne sont pas synchronisés dans le calendrier système (Outlook → Paramètres → Compte → Synchroniser les calendriers), soit ils sont dans un calendrier masqué (app Calendrier → coche-le).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fermer") } }
    )
}

@Composable
private fun PinSetupDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Activer le PIN") },
        text = {
            Column {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter(Char::isDigit).take(4) },
                    label = { Text("PIN 4 chiffres") },
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = pin2,
                    onValueChange = { pin2 = it.filter(Char::isDigit).take(4) },
                    label = { Text("Confirmer le PIN") },
                    singleLine = true
                )
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    pin.length != 4 -> error = "PIN : 4 chiffres requis"
                    pin != pin2 -> error = "Les PIN ne correspondent pas"
                    else -> onConfirm(pin)
                }
            }) { Text("Activer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}

@Composable
private fun ImportDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var json by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Importer JSON") },
        text = {
            OutlinedTextField(
                value = json,
                onValueChange = { json = it },
                label = { Text("Contenu du fichier d'export") },
                minLines = 8,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { if (json.isNotBlank()) onConfirm(json) }) { Text("Importer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}
