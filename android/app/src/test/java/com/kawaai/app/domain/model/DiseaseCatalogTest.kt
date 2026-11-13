package com.kawaai.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiseaseCatalogTest {

    @Test
    fun `class order matches the training contract`() {
        assertEquals(
            listOf("cerscospora", "healthy", "leaf_rust", "phoma"),
            DiseaseCatalog.classNames,
        )
    }

    @Test
    fun `model indices map to the expected diseases`() {
        assertEquals("cerscospora", DiseaseCatalog.forIndex(0)?.className)
        assertEquals("healthy", DiseaseCatalog.forIndex(1)?.className)
        assertEquals("leaf_rust", DiseaseCatalog.forIndex(2)?.className)
        assertEquals("phoma", DiseaseCatalog.forIndex(3)?.className)
        assertNull(DiseaseCatalog.forIndex(4))
    }

    @Test
    fun `unknown class falls back to the raw model label`() {
        assertNull(DiseaseCatalog.forClassName("unknown"))
        assertEquals("unknown", DiseaseCatalog.displayName("unknown"))
    }

    @Test
    fun `only healthy is marked healthy`() {
        assertTrue(DiseaseCatalog.forClassName("healthy")?.isHealthy == true)
        assertTrue(DiseaseCatalog.classNames
            .filterNot { it == "healthy" }
            .none { DiseaseCatalog.forClassName(it)?.isHealthy == true })
    }

    @Test
    fun `confidence bands use the documented thresholds`() {
        assertEquals(ConfidenceBand.HIGH, confidenceBandFor(0.75f))
        assertEquals(ConfidenceBand.HIGH, confidenceBandFor(0.99f))
        assertEquals(ConfidenceBand.MODERATE, confidenceBandFor(0.60f))
        assertEquals(ConfidenceBand.MODERATE, confidenceBandFor(0.749f))
        assertEquals(ConfidenceBand.INCONCLUSIVE, confidenceBandFor(0.599f))
        assertEquals(ConfidenceBand.INCONCLUSIVE, confidenceBandFor(0f))
    }
}
