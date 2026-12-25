package app.morphe.patches.tiktok.interaction.glassvoice

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patches.shared.compat.AppCompatibilities
import app.morphe.patches.tiktok.misc.extension.sharedExtensionPatch
import app.morphe.patches.tiktok.misc.settings.configurableBytecodePatch as bytecodePatch
import app.morphe.patches.tiktok.misc.settings.settingsPatch
import app.morphe.util.addInstruction

private const val VOICE =
    "Lcom/ss/android/ugc/aweme/im/sdk/chat/ui/base/assems/skeleton/content/VoiceAssem;"

@Suppress("unused")
val glassVoiceBubblePatch = bytecodePatch(
    name = "Glass voice messages",
    description = "Draw voice messages in chats on glass with moving colored waves.",
) {
    category("Interface")
    dependsOn(settingsPatch, sharedExtensionPatch)
    compatibleWith(*AppCompatibilities.tiktok())

    execute {
        val method = mutableClassDefBy(VOICE).methods.singleOrNull {
            it.name == "onViewCreated" && it.returnType == "V" &&
                it.parameterTypes.joinToString("") == "Landroid/view/View;"
        } ?: throw PatchException("Glass voice messages: VoiceAssem.onViewCreated not found")
        method.addInstruction(
            0,
            "invoke-static/range {p1 .. p1}, " +
                "Lapp/morphe/extension/tiktok/inbox/GlassVoiceBubble;->attach(Landroid/view/View;)V",
        )
    }
}
