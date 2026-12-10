package com.fabrice.plansms.util

/**
 * Identifiants de notification, répartis par sous-système.
 *
 * Deux composants qui partagent un id se remplacent mutuellement : c'était le
 * cas du relais (4210) et de l'enregistreur (4210), si bien qu'un transfert
 * pendant un enregistrement retirait la notification de service au premier
 * plan de l'autre — incident FGS sous Android 14.
 *
 * Plages : 0990-0999 mises à jour · 4100-4199 enregistreur · 4200-4299 relais
 * · 4300-4399 état global · 1000+identifiant message WhatsApp.
 */
object NotificationIds {
    const val UPDATE = 999

    const val RECORDING_SERVICE = 4210
    const val CALL_PROMPT = 4211

    const val RELAY_FAILURE = 4200
    const val RELAY_DIGEST = 4201
    const val RELAY_FOREGROUND = 4220

    const val ACTIVE_STATUS = 4300
}
