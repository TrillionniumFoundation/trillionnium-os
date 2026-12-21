package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import org.json.JSONException;
import org.json.JSONObject;

/** The General tool's decoded-text domain; token generation has a separate bound. */
final class GeneralAppTextContract {
    static final int TYPE_MAX_SCALARS = 1024;
    static final int TYPE_MAX_UTF8_BYTES = 4096;

    private GeneralAppTextContract() {}

    static boolean permitsTypeText(String value) {
        if (value == null || value.indexOf('\0') >= 0) return false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (Character.isHighSurrogate(c)) {
                if (i + 1 >= value.length() || !Character.isLowSurrogate(value.charAt(i + 1))) return false;
                i++;
            } else if (Character.isLowSurrogate(c)) {
                return false;
            }
        }
        return value.codePointCount(0, value.length()) <= TYPE_MAX_SCALARS
                && value.getBytes(StandardCharsets.UTF_8).length <= TYPE_MAX_UTF8_BYTES;
    }

    static void putPromptLimits(JSONObject prompt, LocalRuntimeConfig configuration) throws JSONException {
        prompt.put("type_text_limit", TYPE_MAX_SCALARS)
                .put("type_text_limit_unit", "unicode_scalars")
                .put("type_text_utf8_limit", TYPE_MAX_UTF8_BYTES)
                .put("generation_max_tokens", GeneralAppSession.generalMaximumTokens(configuration));
    }

    /** Only already parsed, explicit write payloads are rejected here; no new intent is inferred. */
    static void requireKnownNoteText(String owner) {
        GeneralAppNoteFields.Fields fields = GeneralAppNoteFields.parse(owner);
        if (!GeneralAppNoteFields.writeRequested(fields)) return;
        requireNoteField("标题", fields.title);
        requireNoteField("正文", fields.body);
    }

    private static void requireNoteField(String field, String value) {
        if (value != null && !permitsTypeText(value)) {
            throw new IllegalArgumentException("GENERAL_APP_NOTE_TEXT_BOUND: 笔记" + field
                    + "最多支持 1024 个字符（按 Unicode 标量值计）和 4096 字节 UTF-8；请缩短完整内容后再开始。");
        }
    }
}
