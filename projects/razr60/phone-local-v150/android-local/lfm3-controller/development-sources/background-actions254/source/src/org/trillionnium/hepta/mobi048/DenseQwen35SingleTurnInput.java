package org.trillionnium.hepta.mobi048;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Fixed, one-turn compatibility input for the pinned Qwen3.5-4B diagnostic.
 *
 * GENERATED is the byte-for-byte Jinja2 3.1.6 rendering of the unmodified
 * model's actual template with the actual system and user messages below,
 * no tools, add_generation_prompt=true and enable_thinking=false.
 *
 * v0.4.8 dense/no-tools processUserPrompt tokenizes its supplied text without
 * applying a chat template. Its separate system call attempts to render a
 * system-only conversation, which this template correctly rejects.
 *
 * This class is deliberately not a general template engine, a tool adapter,
 * a multi-turn conversation adapter, or an output/answer generator. Any
 * model/template/message change requires a separately reviewed input contract.
 */
public final class DenseQwen35SingleTurnInput {
    public static final String MODEL_SHA = "298fcb5fe7a77ccc79745ae24751560c5ac56874caff4bb39b1f2055bd72b8bb";
    public static final String TEMPLATE_SHA = "7f0e529032c25183bcd66c7f238da2d377f43be754a94e2725a58c4e16d2ed67";
    public static final String SYSTEM_SHA = "aed9691898de498174cc509290142f61b66316f6eeddcb142bf42adfe4d46c59";
    public static final String USER_SHA = "0f6321f067159d35da94b520922ee31cda13cecd271f42783793099a01652813";
    public static final String FORMATTED_SHA = "2e466522e8efa1e3034929b19f3dc47ebfad98918c001d9ef3b3e4aca0f0d2a3";
    public static final String INPUT_MODE = "mobi048-pinned-dense-no-tools-single-turn-formatted-utf8";
    public static final String RENDERER = "Jinja2 3.1.6, original template, system+user, generation=true, thinking=false";
    private static final String GENERATED = "<|im_start|>system\n你是在手机本地运行的助手。请直接、简洁地回答用户指令。<|im_end|>\n<|im_start|>user\n只输出 42。<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n";

    private DenseQwen35SingleTurnInput() {}

    public static String format(String actualModelSha, String actualTemplate,
                                String actualSystem, String actualUser) throws Exception {
        require(MODEL_SHA.equals(actualModelSha), "fixed dense model SHA required");
        require(digest(actualTemplate, 16384).equals(TEMPLATE_SHA), "actual dense template SHA differs");
        require(digest(actualSystem, 4096).equals(SYSTEM_SHA), "fixed system message bytes differ");
        require(digest(actualUser, 4096).equals(USER_SHA), "fixed user message bytes differ");
        byte[] out = GENERATED.getBytes(StandardCharsets.UTF_8);
        require(out.length == 195 && digest(GENERATED, 4096).equals(FORMATTED_SHA),
                "build-generated complete input bytes differ");
        return GENERATED;
    }

    private static String digest(String value, int limit) throws Exception {
        require(value != null && value.length() <= limit, "missing or oversized input");
        StrictJson.unicode(value);
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        require(bytes.length <= limit, "oversized UTF-8 input");
        byte[] sha = MessageDigest.getInstance("SHA-256").digest(bytes);
        StringBuilder out = new StringBuilder(64);
        for (byte b : sha) out.append(String.format(java.util.Locale.ROOT, "%02x", b & 255));
        return out.toString();
    }

    private static void require(boolean value, String message) {
        if (!value) throw new IllegalArgumentException(message);
    }
}
