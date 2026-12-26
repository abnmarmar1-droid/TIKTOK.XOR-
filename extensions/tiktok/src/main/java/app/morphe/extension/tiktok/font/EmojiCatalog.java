/*
 * Copyright 2026 Hushfeed contributors
 * https://github.com/SysAdminDoc/hushfeed
 */
package app.morphe.extension.tiktok.font;

import android.content.Context;

import app.morphe.extension.shared.Logger;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Reads the pinned emoji-font catalog copied into TikTok's assets by the system-font patch. */
public final class EmojiCatalog {
    public static final String ASSET_FOLDER = "tiktokxor_emoji_catalog";
    private static final long MAX_FONT_BYTES = 200L * 1024 * 1024;

    public static final class Choice {
        public final String id;
        public final String name;
        public final String version;
        public final String group;
        public final String url;
        public final String sha256;
        public final long size;
        public final String preview;

        Choice(String id, String name, String version, String group, String url,
               String sha256, long size, String preview) {
            this.id = id;
            this.name = name;
            this.version = version;
            this.group = group;
            this.url = url;
            this.sha256 = sha256;
            this.size = size;
            this.preview = preview;
        }

        public String title() {
            String label = version.isEmpty() ? name : name + " · " + version;
            // The upstream iOS font's Android color-table compatibility could not be verified
            // while packaging offline, so make its experimental status visible in the picker.
            return "emoji_ios".equals(id) ? label + " · تجريبي" : label;
        }
    }

    private EmojiCatalog() {}

    /** Reads all valid choices. A missing catalog leaves the existing manual-import option intact. */
    public static List<Choice> load(Context context) {
        if (context == null) return Collections.emptyList();
        try (InputStream input = context.getAssets().open(ASSET_FOLDER + "/catalog.json")) {
            return parse(input);
        } catch (IOException | JSONException | RuntimeException failure) {
            Logger.printInfo(() -> "Could not read the built-in emoji catalog: " + failure);
            return Collections.emptyList();
        }
    }

    /** Parses a catalog stream; exposed package-wide so its schema can be tested without TikTok. */
    static List<Choice> parse(InputStream input) throws IOException, JSONException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        for (int count; (count = input.read(buffer)) != -1; ) bytes.write(buffer, 0, count);

        JSONObject root = new JSONObject(bytes.toString(StandardCharsets.UTF_8.name()));
        if (root.optInt("schema", -1) != 1) throw new IOException("Unsupported emoji catalog schema");
        JSONArray entries = root.getJSONArray("emoji");
        List<Choice> choices = new ArrayList<>();
        for (int index = 0; index < entries.length(); index++) {
            JSONObject item = entries.optJSONObject(index);
            if (item == null) continue;
            String id = item.optString("id", "");
            String name = item.optString("name", "");
            String version = item.optString("version", "");
            String group = item.optString("group", "");
            String url = item.optString("url", "");
            String sha256 = item.optString("sha256", "").toLowerCase(java.util.Locale.ROOT);
            String preview = item.optString("preview", "");
            long size = item.optLong("size", -1);

            if (!id.matches("[a-zA-Z0-9_-]{1,64}") || name.trim().isEmpty()) continue;
            if (!url.startsWith("https://") || size <= 0 || size > MAX_FONT_BYTES) continue;
            if (!sha256.matches("[0-9a-f]{64}")) continue;
            if (!preview.matches("previews/[a-zA-Z0-9_-]+\\.png")) continue;

            choices.add(new Choice(id, name, version, group, url, sha256, size, preview));
        }
        return Collections.unmodifiableList(choices);
    }
}
