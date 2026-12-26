/*
 * Copyright 2026 Hushfeed contributors
 * https://github.com/SysAdminDoc/hushfeed
 */
package app.morphe.patches.tiktok.interaction.systemfont

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The two platform previews and their catalog metadata ship with the Use system font patch. */
class BuiltInEmojiCatalogPatchTest {
    @Test
    fun `catalog describes the pinned iOS and Samsung emoji fonts`() {
        val catalog = BuiltInEmojiCatalogSource.open("catalog.json")
            ?.use { String(it.readBytes(), Charsets.UTF_8) }
        assertNotNull(catalog)
        assertTrue(catalog!!.contains("\"id\": \"emoji_ios\""))
        assertTrue(catalog.contains("\"id\": \"emoji_samsung\""))
        assertTrue(catalog.contains("\"sha256\""))
        assertTrue(catalog.contains("\"size\""))
        assertTrue(catalog.contains("\"preview\": \"previews/emoji_ios.png\""))
        assertTrue(catalog.contains("\"preview\": \"previews/emoji_samsung.png\""))
    }

    @Test
    fun `every copied preview is a PNG and catalog files are exact`() {
        assertEquals(
            listOf("catalog.json", "previews/emoji_ios.png", "previews/emoji_samsung.png"),
            BUILT_IN_EMOJI_CATALOG_FILES,
        )
        for (file in BUILT_IN_EMOJI_CATALOG_FILES.drop(1)) {
            val bytes = BuiltInEmojiCatalogSource.open(file)?.use { it.readBytes() }
            assertNotNull(file, bytes)
            assertTrue(file, bytes!!.take(8).toByteArray().contentEquals(
                byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a),
            ))
        }
        assertEquals("assets/tiktokxor_emoji_catalog", BUILT_IN_EMOJI_CATALOG_ASSETS)
    }

    @Test
    fun `nothing unlisted rides along`() {
        val folder = BuiltInEmojiCatalogSource::class.java.getResource(BUILT_IN_EMOJI_CATALOG_RESOURCES)
        assertNotNull(folder)
        val shipped = File(folder!!.toURI()).walkTopDown()
            .filter { it.isFile }
            .map { it.relativeTo(File(folder.toURI())).invariantSeparatorsPath }
            .sorted()
            .toList()
        assertEquals(BUILT_IN_EMOJI_CATALOG_FILES.sorted(), shipped)
    }
}
