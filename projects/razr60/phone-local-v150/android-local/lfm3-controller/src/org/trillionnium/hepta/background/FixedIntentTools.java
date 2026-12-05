package org.trillionnium.hepta.background;

/** Closed local tool contracts shared by the ordinary app and background broker.
 * No Android dispatch, authorization, URI, model-supplied component or extras map.
 */
public final class FixedIntentTools {
    public static final String NOTES_CREATE = "notes.create";
    public static final String WEB_SEARCH = "web.search";
    public static final String NOTES_TITLE_EXTRA = "android.intent.extra.TITLE";
    public static final String NAMED_RESULT_SCHEMA = "hepta.fixed-intent-result.v2-named-notes";
    public static final String NAMED_BACKGROUND_SCHEMA = "hepta.background-fixed-intent.v2-named-notes";
    public static final String NAMED_PROFILE_SCHEMA = "hepta.profile-notes-fixed-intent.v2-named-notes";
    public static final int MAX_NOTES_TITLE_UTF16 = 94;

    private static final Profile NOTES = new Profile(NOTES_CREATE,
            "com.motorola.stylus", "com.motorola.stylus.note.text.TextNoteActivity",
            "android.intent.action.SEND", "text/plain", "android.intent.extra.TEXT", "draft_opened");
    private static final Profile SEARCH = new Profile(WEB_SEARCH,
            "com.zui.browser", "com.lenovo.browser.BrowserActivity",
            "android.intent.action.WEB_SEARCH", null, "query", "search_opened");

    private FixedIntentTools() { }

    /** Exact identifiers only; unknown actions have no executable profile. */
    public static Profile forAction(String action) {
        if (NOTES_CREATE.equals(action)) return NOTES;
        if (WEB_SEARCH.equals(action)) return SEARCH;
        return null;
    }

    public static boolean isTool(String action) {
        return forAction(action) != null;
    }

    /** Optional named Notes value, never an arbitrary extras map or a body rewrite. */
    public static void validateNotesTitle(String action,String title) {
        if(title==null)return;
        if(!NOTES_CREATE.equals(action))throw new IllegalArgumentException("NOTES_TITLE_TOOL_REQUIRED");
        if(title.length()>MAX_NOTES_TITLE_UTF16)throw new IllegalArgumentException("NOTES_TITLE_TOO_LONG");
        NOTES.validatePayload(title);
    }
    /** Exactly two known title metadata fields, absent in every legacy body-only proof. */
    public static boolean titleEvidenceMatches(java.util.Map<String,?> proof,String title) {
        if(proof==null)return false;
        if(title==null)return !proof.containsKey("notes_title_sha256")&&!proof.containsKey("notes_title_extra_name");
        try{validateNotesTitle(NOTES_CREATE,title);}catch(IllegalArgumentException invalid){return false;}
        return NOTES_TITLE_EXTRA.equals(proof.get("notes_title_extra_name"))
                &&FixedIntentTarget.payloadSha256(title).equals(proof.get("notes_title_sha256"));
    }
    public static final class Profile {
        public final String action;
        public final String packageName;
        public final String className;
        public final String intentAction;
        public final String mimeType;
        public final String extraName;
        /** Requested observation label; a launch acceptance does not prove opened or saved. */
        public final String outcome;
        public final int maxUtf8Bytes = 4096;
        public final int maxCodePoints = 1024;

        private Profile(String action, String packageName, String className,
                        String intentAction, String mimeType, String extraName, String outcome) {
            this.action = action;
            this.packageName = packageName;
            this.className = className;
            this.intentAction = intentAction;
            this.mimeType = mimeType;
            this.extraName = extraName;
            this.outcome = outcome;
        }

        /** The adapter alone chooses the fixed keys. Neither value becomes a URI,
         * component, action, query, command, or a combined title/body string. */
        public java.util.Map<String,String> extras(String payload,String notesTitle) {
            validatePayload(payload);validateNotesTitle(action,notesTitle);
            java.util.Map<String,String> values=new java.util.LinkedHashMap<String,String>();
            values.put(extraName,payload);
            if(notesTitle!=null)values.put(NOTES_TITLE_EXTRA,notesTitle);
            return java.util.Collections.unmodifiableMap(values);
        }

        /** Validate without trimming, normalizing or rewriting the caller's text.
         * LF/CR/tab and Unicode text are retained. Errors never echo the payload.
         */
        public void validatePayload(String payload) {
            if (payload == null || payload.isEmpty())
                throw new IllegalArgumentException("FIXED_TOOL_PAYLOAD_REQUIRED");
            if (payload.length() > maxCodePoints * 2)
                throw new IllegalArgumentException("FIXED_TOOL_PAYLOAD_TOO_LONG");
            int scalars = 0;
            int utf8Bytes = 0;
            boolean hasContent = false;
            for (int offset = 0; offset < payload.length();) {
                char first = payload.charAt(offset++);
                int point;
                if (Character.isHighSurrogate(first)) {
                    if (offset == payload.length() || !Character.isLowSurrogate(payload.charAt(offset)))
                        throw new IllegalArgumentException("FIXED_TOOL_PAYLOAD_INVALID_UNICODE");
                    point = Character.toCodePoint(first, payload.charAt(offset++));
                } else {
                    if (Character.isLowSurrogate(first))
                        throw new IllegalArgumentException("FIXED_TOOL_PAYLOAD_INVALID_UNICODE");
                    point = first;
                }
                if (point == 0) throw new IllegalArgumentException("FIXED_TOOL_PAYLOAD_NUL");
                scalars++;
                utf8Bytes += point <= 0x7f ? 1 : point <= 0x7ff ? 2 : point <= 0xffff ? 3 : 4;
                if (scalars > maxCodePoints || utf8Bytes > maxUtf8Bytes)
                    throw new IllegalArgumentException("FIXED_TOOL_PAYLOAD_TOO_LONG");
                hasContent |= !Character.isWhitespace(point) && !Character.isSpaceChar(point);
            }
            if (!hasContent) throw new IllegalArgumentException("FIXED_TOOL_PAYLOAD_BLANK");
        }
    }
}
