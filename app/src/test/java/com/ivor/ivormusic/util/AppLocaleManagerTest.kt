package com.ivor.ivormusic.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLocaleManagerTest {

    @Test
    fun `supportedLanguages includes required Indian and global scripts`() {
        val tags = AppLocaleManager.supportedLanguages.map { it.tag }
        assertTrue(tags.contains(""))
        assertTrue(tags.contains("en"))
        assertTrue(tags.contains("hi"))
        assertTrue(tags.contains("te"))
        assertTrue(tags.contains("ta"))
        assertTrue(tags.contains("ar"))
        assertEquals(29, tags.size)
    }

    @Test
    fun `nativeNameForTag returns native script labels`() {
        assertNull(AppLocaleManager.nativeNameForTag(""))
        assertEquals("English", AppLocaleManager.nativeNameForTag("en"))
        assertEquals("हिन्दी", AppLocaleManager.nativeNameForTag("hi"))
        assertEquals("తెలుగు", AppLocaleManager.nativeNameForTag("te"))
        assertEquals("தமிழ்", AppLocaleManager.nativeNameForTag("ta"))
        assertEquals("العربية", AppLocaleManager.nativeNameForTag("ar"))
    }
}