package com.gal.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsBackupTest {
    @Test fun intsAreClampedToTheirRange() {
        assertEquals(6, SettingsBackup.cleanInt("grid_columns", 9999))
        assertEquals(2, SettingsBackup.cleanInt("grid_columns", -3))
        assertEquals(14, SettingsBackup.cleanInt("trash_soon_days", 99))
    }

    @Test fun securitySettingsAreNeverRestorable() {
        listOf(
            "biometric_lock", "secure_delete", "strip_exif",
            "block_screenshots", "filter_touches", "secure_thumbnail_cache",
        ).forEach { key ->
            assertFalse("$key must not be in the backup schema", key in SettingsBackup.schema)
            assertNull(SettingsBackup.cleanInt(key, 1))
            assertNull(SettingsBackup.cleanString(key, "x"))
        }
    }

    @Test fun unknownKeysAreIgnored() {
        assertNull(SettingsBackup.cleanInt("nope", 1))
        assertFalse(SettingsBackup.isBool("nope"))
        assertNull(SettingsBackup.cleanIdSet("nope", listOf("1")))
    }

    @Test fun stringsMustBeShortAndSimple() {
        assertEquals("nord", SettingsBackup.cleanString("ptyxis_palette", "nord"))
        assertNull(SettingsBackup.cleanString("ptyxis_palette", "../../etc"))
        assertNull(SettingsBackup.cleanString("ptyxis_palette", "x".repeat(41)))
        assertNull(SettingsBackup.cleanString("ptyxis_palette", ""))
    }

    @Test fun idSetsKeepOnlyNumericIds() {
        val cleaned = SettingsBackup.cleanIdSet("pinned_album_ids", listOf("1", "abc", "22", "1"))!!
        assertEquals(setOf("1", "22"), cleaned)
        assertTrue(SettingsBackup.isBool("haptic_feedback"))
    }
}
