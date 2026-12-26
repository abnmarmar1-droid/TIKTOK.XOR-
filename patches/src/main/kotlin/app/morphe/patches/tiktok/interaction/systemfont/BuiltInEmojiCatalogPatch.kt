/*
 * Copyright 2026 Hushfeed contributors
 * https://github.com/SysAdminDoc/hushfeed
 */
package app.morphe.patches.tiktok.interaction.systemfont

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile

/** The folder TikTok XOR's extension reads for its bundled emoji catalog and previews. */
internal const val BUILT_IN_EMOJI_CATALOG_ASSETS = "assets/tiktokxor_emoji_catalog"

/** Where the catalog and preview images sit in the patches' own resources. */
internal const val BUILT_IN_EMOJI_CATALOG_RESOURCES = "/emoji-catalog"

/** Only metadata and small previews ship; the large emoji fonts are downloaded when chosen. */
internal val BUILT_IN_EMOJI_CATALOG_FILES = listOf(
    "catalog.json",
    "previews/emoji_ios.png",
    "previews/emoji_samsung.png",
)

/** Puts the catalog and its two requested platform previews in TikTok's assets. */
internal val builtInEmojiCatalogPatch = patch {
    execute {
        for (file in BUILT_IN_EMOJI_CATALOG_FILES) {
            val input = BuiltInEmojiCatalogSource.open(file)
                ?: throw PatchException("Use system font: the emoji catalog is missing $file.")
            val target = resourceFile("$BUILT_IN_EMOJI_CATALOG_ASSETS/$file")
            target.parentFile?.mkdirs()
            input.use { from -> target.outputStream().use { from.copyTo(it) } }
        }
    }
}

internal object BuiltInEmojiCatalogSource {
    fun open(file: String) =
        BuiltInEmojiCatalogSource::class.java.getResourceAsStream("$BUILT_IN_EMOJI_CATALOG_RESOURCES/$file")
}
