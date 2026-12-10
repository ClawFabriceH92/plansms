package com.fabrice.plansms.security

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * PIN 4 chiffres : dérivation PBKDF2-HMAC-SHA256 avec sel aléatoire et
 * itérations (l'ancien SHA-256 nu se cassait en quelques millisecondes sur une
 * copie du fichier de préférences), plus un verrouillage temporaire après
 * plusieurs échecs.
 *
 * Aucun PIN par défaut : si aucun PIN n'est défini, [verify] refuse tout code
 * (l'ancien repli sur « 0000 » rendait la protection de l'onglet Audio
 * décorative).
 */
object PinManager {
    private const val PREFS = "plansms_pin"
    private const val KEY_HASH = "pin_hash"
    private const val KEY_ENABLED = "pin_enabled"
    private const val KEY_BIOMETRIC = "biometric_enabled"
    private const val KEY_FAILED = "pin_failed_attempts"
    private const val KEY_LOCK_UNTIL = "pin_lock_until"

    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH = 256
    private const val SALT_BYTES = 16

    private const val MAX_ATTEMPTS = 5
    private const val LOCK_MS = 60_000L          // palier de base
    private const val MAX_LOCK_MS = 15 * 60_000L // plafond

    private const val PREFIX = "pbkdf2"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Ancien format (SHA-256 nu) : conservé uniquement pour migrer un PIN existant. */
    private fun legacyHash(pin: String): String =
        MessageDigest.getInstance("SHA-256").digest(pin.toByteArray()).joinToString("") { "%02x".format(it) }

    private fun derive(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_LENGTH)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun encode(pin: String): String {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val hash = derive(pin, salt, ITERATIONS)
        val b64 = Base64.NO_WRAP
        return listOf(
            PREFIX,
            ITERATIONS.toString(),
            Base64.encodeToString(salt, b64),
            Base64.encodeToString(hash, b64)
        ).joinToString("${'$'}")
    }

    fun isEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, false) && isPinSet(context)

    /** Un PIN a-t-il réellement été défini ? */
    fun isPinSet(context: Context): Boolean =
        !prefs(context).getString(KEY_HASH, null).isNullOrEmpty()

    fun enable(context: Context, pin: String) {
        prefs(context).edit()
            .putBoolean(KEY_ENABLED, true)
            .putString(KEY_HASH, encode(pin))
            .putInt(KEY_FAILED, 0)
            .putLong(KEY_LOCK_UNTIL, 0)
            .apply()
    }

    fun disable(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_ENABLED, false)
            .remove(KEY_HASH)
            .putInt(KEY_FAILED, 0)
            .putLong(KEY_LOCK_UNTIL, 0)
            .apply()
    }

    /** Déverrouillage par empreinte/visage en complément du PIN. */
    fun isBiometricEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_BIOMETRIC, false)

    fun setBiometricEnabled(context: Context, on: Boolean) {
        prefs(context).edit().putBoolean(KEY_BIOMETRIC, on).apply()
    }

    /** Millisecondes restantes avant de pouvoir réessayer (0 = pas de blocage). */
    fun lockRemainingMs(context: Context): Long {
        val until = prefs(context).getLong(KEY_LOCK_UNTIL, 0)
        return (until - System.currentTimeMillis()).coerceAtLeast(0)
    }

    /**
     * Vérifie le PIN. Retourne false si aucun PIN n'est défini, si un blocage
     * temporaire est en cours, ou si le code est faux.
     */
    fun verify(context: Context, pin: String): Boolean {
        if (lockRemainingMs(context) > 0) return false
        val stored = prefs(context).getString(KEY_HASH, null) ?: return false
        if (stored.isEmpty()) return false

        val upgrade = !stored.startsWith("${PREFIX}${'$'}")
        val ok = if (upgrade) legacyHash(pin) == stored else verifyPbkdf2(pin, stored)

        if (!ok) {
            registerFailure(context)
            return false
        }
        val editor = prefs(context).edit().putInt(KEY_FAILED, 0).putLong(KEY_LOCK_UNTIL, 0)
        // Migration transparente d'un ancien hash SHA-256 vers PBKDF2.
        if (upgrade) editor.putString(KEY_HASH, encode(pin))
        editor.apply()
        return true
    }

    private fun verifyPbkdf2(pin: String, stored: String): Boolean = try {
        val parts = stored.split("${'$'}")
        if (parts.size != 4) false else {
            val iterations = parts[1].toIntOrNull() ?: return false
            val salt = Base64.decode(parts[2], Base64.NO_WRAP)
            val expected = Base64.decode(parts[3], Base64.NO_WRAP)
            MessageDigest.isEqual(derive(pin, salt, iterations), expected)
        }
    } catch (e: Exception) {
        false
    }

    private fun registerFailure(context: Context) {
        val p = prefs(context)
        val failures = p.getInt(KEY_FAILED, 0) + 1
        val editor = p.edit().putInt(KEY_FAILED, failures)
        if (failures >= MAX_ATTEMPTS) {
            val palier = failures / MAX_ATTEMPTS
            val lock = (LOCK_MS * palier).coerceAtMost(MAX_LOCK_MS)
            editor.putLong(KEY_LOCK_UNTIL, System.currentTimeMillis() + lock)
        }
        editor.apply()
    }
}
