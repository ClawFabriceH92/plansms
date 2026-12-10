package com.fabrice.plansms.logic

/**
 * Normalisation des numéros de téléphone, commune à tous les comparateurs de
 * l'app. Les implémentations divergentes (auto-réponse qui ne convertissait pas
 * `+33`, relais qui ne gardait que 9 chiffres) faisaient échouer les
 * comparaisons entre un numéro saisi au format national et le même numéro reçu
 * au format international.
 *
 * Logique pure, sans Android : testée unitairement.
 */
object PhoneNumber {

    /**
     * Forme canonique : les numéros français en `0X XX XX XX XX`, les étrangers
     * en `+NN…`. Permet de rapprocher `06…`, `+336…` et `00336…`.
     */
    fun canonical(number: String): String {
        var digits = number.filter { it.isDigit() || it == '+' }
        if (digits.startsWith("0033")) digits = "+33" + digits.drop(4)
        if (digits.startsWith("00") && digits.length > 4) digits = "+" + digits.drop(2)
        if (digits.startsWith("+33")) digits = "0" + digits.drop(3)
        return digits
    }

    /** 9 derniers chiffres : clé de rapprochement stable entre formats. */
    fun matchKey(number: String): String = number.filter { it.isDigit() }.takeLast(9)

    /** Deux chaînes désignent-elles le même correspondant ? */
    fun same(a: String, b: String): Boolean {
        val ca = canonical(a)
        val cb = canonical(b)
        if (ca.isNotEmpty() && ca == cb) return true
        val ka = matchKey(a)
        val kb = matchKey(b)
        return ka.length >= 9 && ka == kb
    }
}
