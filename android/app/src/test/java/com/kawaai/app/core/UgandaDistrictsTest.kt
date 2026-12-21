package com.kawaai.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UgandaDistrictsTest {

    @Test
    fun `all Ugandan districts are available`() {
        assertTrue(UgandaDistricts.all.contains("Gulu"))
        assertTrue(UgandaDistricts.all.contains("Kampala"))
        assertTrue(UgandaDistricts.all.contains("Arua"))
        assertTrue(UgandaDistricts.all.contains("Kasese"))
        assertTrue(UgandaDistricts.all.contains("Mbale"))
        assertTrue(UgandaDistricts.all.contains("Nebbi"))
        assertTrue(UgandaDistricts.all.contains("Zombo"))
        assertTrue(UgandaDistricts.all.size >= 135)
    }

    @Test
    fun `district list has no duplicate names`() {
        val duplicates = UgandaDistricts.all
            .groupingBy { it.lowercase() }
            .eachCount()
            .filter { it.value > 1 }
        assertTrue(duplicates.isEmpty())
    }

    @Test
    fun `search finds districts by partial case-insensitive name`() {
        assertEquals(listOf("Gulu"), UgandaDistricts.matches("gulu"))
        assertEquals(listOf("Masaka", "Masindi"), UgandaDistricts.matches("mas"))
        assertTrue(UgandaDistricts.matches("  ").isEmpty())
    }

    @Test
    fun `typed district is used when no suggestion was tapped`() {
        assertEquals("Gulu", UgandaDistricts.resolve("", "Gulu"))
        assertEquals("Gulu", UgandaDistricts.resolve("", "  Gulu  "))
        assertEquals("Gulu", UgandaDistricts.resolve("Gulu", "Gu"))
        assertEquals("", UgandaDistricts.resolve("", "  "))
    }

    @Test
    fun `exact match detection drives the use typed option`() {
        assertTrue(UgandaDistricts.hasExact("gulu"))
        assertFalse(UgandaDistricts.hasExact("Gullu"))
    }
}
