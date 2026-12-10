package com.fabrice.plansms.relay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RelayProgressTest {

    private val detail = "Envoyé : 0612345678, jean@exemple.fr · Échec : 0698765432 (Numéro invalide)"

    @Test
    fun `destinataires servis relus dans le detail`() {
        assertEquals(
            listOf("0612345678", "jean@exemple.fr"),
            RelayProgress.delivered(detail)
        )
    }

    @Test
    fun `un destinataire deja servi n'est pas renvoye`() {
        assertTrue(RelayProgress.isServed(detail, "0612345678"))
        assertTrue(RelayProgress.isServed(detail, "JEAN@exemple.fr"))
        assertFalse(RelayProgress.isServed(detail, "0698765432"))
    }

    @Test
    fun `detail cumulatif conserve les destinataires des tentatives precedentes`() {
        val merged = RelayProgress.compose(
            RelayProgress.delivered(detail) + "0698765432",
            emptyList()
        )
        assertEquals("Envoyé : 0612345678, jean@exemple.fr, 0698765432", merged)
        assertTrue(RelayProgress.isServed(merged, "0612345678"))
    }

    @Test
    fun `detail sans succes reste lisible`() {
        assertEquals("Échec : a (x)", RelayProgress.compose(emptyList(), listOf("a (x)")))
        assertEquals("Aucun destinataire", RelayProgress.compose(emptyList(), emptyList()))
        assertEquals(emptyList<String>(), RelayProgress.delivered("Aucun destinataire"))
    }
}
