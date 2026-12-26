package app.morphe.patches.tiktok.interaction.glassvoice

import app.morphe.util.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patches.shared.compat.AppCompatibilities
import app.morphe.patches.tiktok.misc.extension.sharedExtensionPatch
import app.morphe.patches.tiktok.misc.settings.configurableBytecodePatch as bytecodePatch
import app.morphe.patches.tiktok.misc.settings.settingsPatch
import app.morphe.util.addInstruction

private const val VOICE =
    "Lcom/ss/android/ugc/aweme/im/sdk/chat/ui/base/assems/skeleton/content/VoiceAssem;"

// Obfuscated names, checked against 48.3.3.
private const val WAVEFORM = "LX/0Szy;"
private const val LIVE_WAVE = "LX/0Sy5;"
private const val RECORD_FIELD =
    "Lcom/ss/android/ugc/aweme/im/chatroom/input/components/record/RecordFieldAssem;"

private const val MIC =
    "Lcom/ss/android/ugc/aweme/im/chatroom/input/components/record/RecordBtnAssem;"
private const val TITLE_BAR =
    "Lcom/ss/android/ugc/aweme/im/chatroom/common/titlebar/api/BaseIMTitleBarAssem;"
private const val SHORTCUTS = "Lcom/ss/android/ugc/aweme/im/actionbar/serviceimpl/ActionBarUIAssem;"
private const val LOOK = "Lapp/morphe/extension/tiktok/inbox/ChatLook;"
private const val BUBBLE = "Lapp/morphe/extension/tiktok/inbox/GlassVoiceBubble;"
private const val RECORD_BAR = "Lapp/morphe/extension/tiktok/inbox/GlassRecordBar;"

@Suppress("unused")
val glassVoiceBubblePatch = bytecodePatch(
    name = "Glass voice messages",
    description = "Show waves while a voice message plays, and a glass bar while recording.",
) {
    category("Interface")
    dependsOn(settingsPatch, sharedExtensionPatch)
    compatibleWith(*AppCompatibilities.tiktok())

    execute {
        fun hook(owner: String, name: String, parameter: String, call: String) {
            val method = mutableClassDefBy(owner).methods.singleOrNull {
                it.name == name && it.returnType == "V" &&
                    it.parameterTypes.joinToString("") == parameter
            } ?: throw PatchException("Glass voice messages: $owner->$name not found")
            method.addInstruction(0, call)
        }

        // Chat look: the mic button and the shortcut row mark a chat screen.
        hook(
            MIC, "onViewCreated", "Landroid/view/View;",
            "invoke-static/range {p1 .. p1}, $LOOK->composer(Landroid/view/View;)V",
        )
        hook(
            SHORTCUTS, "onViewCreated", "Landroid/view/View;",
            "invoke-static/range {p1 .. p1}, $LOOK->shortcuts(Landroid/view/View;)V",
        )
        hook(
            TITLE_BAR, "onViewCreated", "Landroid/view/View;",
            "invoke-static/range {p1 .. p1}, $LOOK->titleBar(Landroid/view/View;)V",
        )
        // Loading spinner: draw the logo in place of the two dots.
        mutableClassDefBy("Lcom/ss/android/ugc/tools/view/widget/DoubleColorBallAnimationView;")
            .methods.single { it.name == "onDraw" }.addInstructions(
                0,
                """
                    invoke-static { p0, p1 }, Lapp/morphe/extension/tiktok/theme/LogoLoader;->draw(Landroid/view/View;Landroid/graphics/Canvas;)Z
                    move-result v0
                    if-eqz v0, :dots
                    return-void
                    :dots
                    nop
                """,
            )
        // TikTok's Tux spinner, used on the feed and in status screens.
        mutableClassDefBy("LX/06yl;").methods.single { it.name == "onDraw" }.addInstructions(
            0,
            """
                invoke-static { p0, p1 }, Lapp/morphe/extension/tiktok/theme/LogoLoader;->draw(Landroid/view/View;Landroid/graphics/Canvas;)Z
                move-result v0
                if-eqz v0, :dots
                return-void
                :dots
                nop
            """,
        )
        // TikTok's Tux spinner, used on the feed and in status screens.
        mutableClassDefBy("LX/06yl;").methods.single { it.name == "onDraw" }.addInstructions(
            0,
            """
                invoke-static { p0, p1 }, Lapp/morphe/extension/tiktok/theme/LogoLoader;->draw(Landroid/view/View;Landroid/graphics/Canvas;)Z
                move-result v0
                if-eqz v0, :dots
                return-void
                :dots
                nop
            """,
        )
        // Sent message: TikTok's own bubble, with waves while it plays.
        hook(
            VOICE, "onViewCreated", "Landroid/view/View;",
            "invoke-static/range {p1 .. p1}, $BUBBLE->attach(Landroid/view/View;)V",
        )
        hook(
            WAVEFORM, "setProgress", "F",
            "invoke-static/range {p0 .. p1}, $BUBBLE->progress(Landroid/view/View;F)V",
        )
        // Recording bar: glass, voice bars and waves.
        hook(
            RECORD_FIELD, "onViewCreated", "Landroid/view/View;",
            "invoke-static/range {p1 .. p1}, $RECORD_BAR->attach(Landroid/view/View;)V",
        )
        hook(
            LIVE_WAVE, "LIZLLL", "Ljava/util/List;",
            "invoke-static/range {p0 .. p1}, $RECORD_BAR->level(Landroid/view/View;Ljava/util/List;)V",
        )
    }
}
