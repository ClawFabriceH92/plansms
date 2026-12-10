package com.fabrice.plansms.relay

/**
 * Suivi des destinataires déjà servis par le relais.
 *
 * `RelayItem.detail` accumule le résultat des tentatives : « Envoyé : a, b ·
 * Échec : c (motif) ». Sans relire cette liste, une reprise renvoyait le
 * message à *tous* les destinataires, y compris ceux déjà servis — SMS facturés
 * en double, jusqu'à `maxAttempts` fois.
 *
 * Logique pure, sans Android : testée unitairement.
 */
object RelayProgress {

    private const val SENT_PREFIX = "Envoyé : "
    private const val SEPARATOR = " · "

    /** Destinataires servis d'après le détail de la dernière tentative. */
    fun delivered(detail: String): List<String> =
        detail.split(SEPARATOR)
            .firstOrNull { it.startsWith(SENT_PREFIX) }
            ?.removePrefix(SENT_PREFIX)
            ?.split(", ")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()

    /** Vrai si ce destinataire figure déjà parmi ceux servis. */
    fun isServed(detail: String, recipient: String): Boolean =
        delivered(detail).any { it.equals(recipient.trim(), ignoreCase = true) }

    /** Construit le détail cumulatif d'une tentative. */
    fun compose(delivered: List<String>, failed: List<String>): String = buildString {
        if (delivered.isNotEmpty()) append(SENT_PREFIX).append(delivered.joinToString(", "))
        if (failed.isNotEmpty()) {
            if (isNotEmpty()) append(SEPARATOR)
            append("Échec : ").append(failed.joinToString(", "))
        }
        if (isEmpty()) append("Aucun destinataire")
    }
}
