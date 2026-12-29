package com.mixplayer.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerPreferencesLogicTest {

    @Test
    fun pinCrypto_hashesAndVerifiesWithSalt() {
        val salt = PinCrypto.generateSaltHex()
        val hash = PinCrypto.hashPin("4829", salt)

        assertTrue(PinCrypto.verifyPin("4829", salt, hash))
        assertFalse(PinCrypto.verifyPin("4820", salt, hash))
        assertFalse(PinCrypto.verifyPin("", salt, hash))

        val secondSalt = PinCrypto.generateSaltHex()
        assertNotEquals(salt, secondSalt)
        assertNotEquals(hash, PinCrypto.hashPin("4829", secondSalt))
    }

    @Test
    fun positionsSerialization_roundTripsValidEntries() {
        val input = mapOf(101L to 45_000L, 202L to 120_500L)
        val raw = serializePositionsMap(input)
        val parsed = parsePositionsString(raw)
        assertEquals(input, parsed)
    }

    @Test
    fun parsePositionsString_ignoresMalformedAndNonPositiveEntries() {
        val parsed = parsePositionsString("10:5000;bad;20:-10;30:0;40:abc;50:9000")
        assertEquals(mapOf(10L to 5000L, 50L to 9000L), parsed)
        assertEquals(emptyMap<Long, Long>(), parsePositionsString(""))
    }
}
