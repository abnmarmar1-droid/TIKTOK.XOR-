TikTok XOR UI and live-emoji improvement patch

Apply this ZIP from the ROOT of the matching TikTok XOR source project.
It contains only the six changed Java source files, preserving their full project paths.

Changes:
1. Reapplies the See-through/Glass bottom navigation pass after TikTok's deferred first-tab inflation.
2. Increases settings row typography, card spacing and corner radius for a more legible modern layout.
3. Limits the custom purple XOR loading mark to a short 1.8-second accent, then lets TikTok draw its native loading indicator.
4. Rebuilds emoji fallback caches after choosing/resetting an emoji set and refreshes visible TextViews, reprocessing EmojiCompat emoji spans while preserving other spans.
5. Enlarges bundled emoji preview cards and removes Microsoft Fluent from the picker list.
6. Updates the imported-emoji setting description to avoid promising a full app restart.

Important:
- This is a source patch, not an APK.
- Build and test the project after applying. Build validation was blocked here because Gradle 9.9.4 could not be downloaded (DNS/network unavailable).
- The limited purple loader change falls back to TikTok's native spinner after 1.8 seconds; it does not suppress a genuine ongoing network load.
- The first glass-bar fix retries while the activity remains in front; verify on the exact TikTok version/device.
