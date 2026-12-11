package dev.ukorganizer.device

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguageOverridesTest {
    @Test fun knownValuesGetUk() {
        listOf("CgJkZQoCZW4KAmph", "CgJlbg", "CgJkZQoCZW4KAmVzCgJmcgoCaGkKAml0CgJqYQoCemgKB3poX0hhbnQ").forEach {
            assertTrue(LanguageOverrides.hasUkrainian(LanguageOverrides.addUkrainian(it)))
        }
    }
    @Test fun repeatedAdditionIsStable() {
        val value = LanguageOverrides.addUkrainian("CgJlbg")
        assertEquals(value, LanguageOverrides.addUkrainian(value))
    }
    @Test fun unknownFieldsArePreserved() {
        val input = "CgJlbhgB"
        val result = LanguageOverrides.addUkrainian(input)
        assertTrue(result.contains("CgJlbhgB"))
    }
    @Test(expected = IllegalArgumentException::class)
    fun malformedDataRejected() { LanguageOverrides.addUkrainian("////") }
}
