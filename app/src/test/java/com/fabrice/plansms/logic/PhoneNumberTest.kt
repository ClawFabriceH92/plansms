package com.fabrice.plansms.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNumberTest {

    @Test
    fun `formats francais ramenes a la forme nationale`() {
        assertEquals("0612345678", PhoneNumber.canonical("+33 6 12 34 56 78"))
        assertEquals("0612345678", PhoneNumber.canonical("0033612345678"))
        assertEquals("0612345678", PhoneNumber.canonical("06.12.34.56.78"))
    }

    @Test
    fun `numeros etrangers conserves en international`() {
        assertEquals("+447911123456", PhoneNumber.canonical("00447911123456"))
        assertEquals("+447911123456", PhoneNumber.canonical("+44 7911 123456"))
    }

    @Test
    fun `exclusion auto-reponse`() {
        // Le cas du rapport : liste saisie en national, SMS reçu en international.
        assertTrue(PhoneNumber.same("06 12 34 56 78", "+33612345678"))
        assertTrue(PhoneNumber.same("0612345678", "0033612345678"))
        assertFalse(PhoneNumber.same("0612345678", "+33612345679"))
    }

    @Test
    fun `numeros courts compares tels quels`() {
        assertTrue(PhoneNumber.same("36177", "36177"))
        assertFalse(PhoneNumber.same("36177", "36178"))
    }

    @Test
    fun `cle de rapprochement sur neuf chiffres`() {
        assertEquals("612345678", PhoneNumber.matchKey("+33 6 12 34 56 78"))
        assertEquals("", PhoneNumber.matchKey(""))
    }
}
