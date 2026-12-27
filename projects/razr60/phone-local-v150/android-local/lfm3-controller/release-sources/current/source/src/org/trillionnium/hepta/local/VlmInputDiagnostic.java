package org.trillionnium.hepta.local;

import java.nio.charset.CharacterCodingException;

/** Bounded diagnosis of an already rejected visual input.
 * CURRENT_FRAME retains the original direct cause for trusted in-process
 * classification. Direct diagnostic stack rendering never traverses cause or
 * suppressed failures. Only the original private root-refresh flag selects recovery;
 * messages, diagnostic codes and nested causes never select recovery. */
final class VlmInputDiagnostic {
    private VlmInputDiagnostic() {}
    enum Stage { UNKNOWN, PROMPT_TEXT, SYSTEM_TEXT, MEDIA_MARKER, CURRENT_FRAME }
    enum Code {
        UNKNOWN,
        TEXT_MISSING_OR_NUL,
        TEXT_INVALID_UTF8,
        TEXT_TOO_LARGE,
        RESERVED_MEDIA_MARKER,
        GENERAL_APP_ACTION_WINDOW_CHANGED,
        GENERAL_APP_AX_TEXT_BOUND,
        GENERAL_APP_FOCUSED_WINDOW_AMBIGUOUS,
        GENERAL_APP_LOWER_WINDOW_NOT_PASSIVE,
        GENERAL_APP_OWNED_SCREENSHOT_DISPLAY_CHANGED,
        GENERAL_APP_OWNED_SCREENSHOT_GEOMETRY_REQUIRED,
        GENERAL_APP_PHYSICAL_DISPLAY_REFUSED,
        GENERAL_APP_ROOT_PACKAGE_OWNER,
        GENERAL_APP_ROOT_REFRESH_STALE,
        GENERAL_APP_ROOT_UNAVAILABLE,
        GENERAL_APP_ROOT_WINDOW_OWNER,
        GENERAL_APP_SCREENSHOT_DISPLAY_OR_ROTATION_CHANGED,
        GENERAL_APP_SELECTED_WINDOW_GONE,
        GENERAL_APP_TARGET_DISPLAY_NOT_OBSERVED,
        GENERAL_APP_TARGET_WINDOWS_EMPTY,
        GENERAL_APP_TARGET_WINDOWS_UNAVAILABLE,
        GENERAL_APP_VISUAL_GRAPH_CHANGED,
        GENERAL_APP_VISUAL_OBSERVATION_EXPIRED,
        GENERAL_APP_VISUAL_OBSERVATION_RETIRED,
        GENERAL_APP_VISUAL_TASK_CHANGED,
        GENERAL_APP_WINDOWS_UNKNOWN,
        GENERAL_APP_WINDOW_CUSTODY,
        GENERAL_APP_WINDOW_ID_DUPLICATE,
        GENERAL_APP_WINDOW_OWNER_OR_TYPE,
        GENERAL_APP_WINDOW_READ_DEADLINE,
        GENERAL_APP_WINDOW_SET_TOO_LARGE,
        GENERAL_APP_WINDOW_SET_UNSUPPORTED,
        GENERAL_APP_WINDOW_TASK_SET_CHANGED,
        GENERAL_APP_WINDOW_TYPE_UNKNOWN,
        MANUAL_LOGIN_OWNER_CLOSED,
        NO_LIVE_FRAME_CHECK,
        ORIGINAL_TASK_EXPIRED,
        OWNED_DISPLAY_INVALID,
        PROFILE_WINDOW_IDENTITY_INVALID,
        PROFILE_WINDOW_LIFETIME_INVALID,
        PROFILE_WINDOW_PROOF_STALE_OR_DIFFERENT,
        PROFILE_WINDOW_SCHEMA_INVALID,
        PROFILE_WINDOW_TARGET_MISMATCH,
        PROFILE_WINDOW_TASK_INVALID,
        PROFILE_WINDOW_TRAILING_DATA,
        PROFILE_WINDOW_USER_MISMATCH,
        PROFILE_WINDOW_WIRE_INVALID,
        PROFILE_WINDOW_WIRE_NONCANONICAL,
        PROFILE_WINDOW_WIRE_TRUNCATED,
        PUBLIC_SCOPE_APP_CROSSCHECK_INVALID,
        PUBLIC_SCOPE_APP_DISPLAY_INVALID,
        PUBLIC_SCOPE_CREDENTIALS_NOT_INSECURE,
        PUBLIC_SCOPE_CURRENT_USER_INVALID,
        PUBLIC_SCOPE_DISPLAY_FLAGS_GROUP_INVALID,
        PUBLIC_SCOPE_DISPLAY_IDENTITY_INVALID,
        PUBLIC_SCOPE_LEASE_RETIRED,
        PUBLIC_SCOPE_LIFETIME_IDENTITY_CHANGED,
        PUBLIC_SCOPE_LIVE_OWNER_MISSING,
        PUBLIC_SCOPE_PHYSICAL_DEVICE_IDENTITY_INVALID,
        PUBLIC_SCOPE_READBACK_BINDING_INVALID,
        PUBLIC_SCOPE_READBACK_CLOCK_INVALID,
        PUBLIC_SCOPE_READBACK_INVALID,
        PUBLIC_SCOPE_READBACK_NONCANONICAL,
        PUBLIC_SCOPE_READBACK_SCHEMA_SCOPE_INVALID,
        PUBLIC_SCOPE_READBACK_STALE,
        PUBLIC_SCOPE_READBACK_TIME_REVERSED,
        PUBLIC_SCOPE_READBACK_TRAILING_DATA,
        PUBLIC_SCOPE_READBACK_TRUNCATED,
        PUBLIC_SCOPE_REMOVAL_IME_INVALID,
        PUBLIC_SCOPE_REQUEST_REPLAY_OR_LIMIT,
        PUBLIC_SCOPE_RESPONSE_IDENTITY_CHANGED,
        PUBLIC_SCOPE_ROOT_PRIVILEGES_REQUIRED,
        PUBLIC_SCOPE_RPC_PROVENANCE_INVALID,
        PUBLIC_SCOPE_WIRE_INVALID,
        RESOURCE_NOT_ACTIVE,
        RESPONSE_DISPLAY_CHANGED,
        RESPONSE_DISPLAY_MISMATCH,
        RESPONSE_LEASE_INVALID,
        RESPONSE_TARGET_CHANGED,
        ROOT_CONNECTION_UNAVAILABLE,
        ROOT_PEER_INVALID,
        ROOT_REQUEST_CANCELLED,
        ROOT_REQUEST_LENGTH,
        ROOT_RESPONSE_IDENTITY_CHANGED,
        ROOT_RESPONSE_JSON_INVALID,
        ROOT_RESPONSE_LENGTH,
        ROOT_RESPONSE_SCOPE_CHANGED,
        ROOT_RESPONSE_STATE_UNKNOWN,
        RPC_DEADLINE_INVALID,
        RUN_NOT_CURRENT,
        RUN_SERVICE_OR_MODEL_CHANGED,
        SELECTION_MODE_CHANGED;
    }
    static IllegalArgumentException rejected(Stage stage,Exception failure) {
        Stage actual=stage==null?Stage.UNKNOWN:stage;
        Code code=classify(actual,failure);
        String message="HEPTA_VISUAL_INPUT_REJECTED_V1 stage="
                +actual.name()+" code="+code.name();
        // Keep exact provenance without granting recovery. Session checks only
        // the direct cause's original private flag, never a message or cause chain.
        if(actual==Stage.CURRENT_FRAME)
            return new CurrentFrameRejection(message,failure);
        return new IllegalArgumentException(message);
    }
    private static final class CurrentFrameRejection extends IllegalArgumentException {
        CurrentFrameRejection(String message,Exception failure) {
            super(message,failure);
        }
        private IllegalArgumentException printable() {
            IllegalArgumentException safe=new IllegalArgumentException(getMessage());
            safe.setStackTrace(getStackTrace());
            return safe;
        }
        @Override public void printStackTrace() {
            printStackTrace(System.err);
        }
        @Override public void printStackTrace(java.io.PrintStream out) {
            printable().printStackTrace(out);
        }
        @Override public void printStackTrace(java.io.PrintWriter out) {
            printable().printStackTrace(out);
        }
    }
    private static Code classify(Stage stage,Exception failure) {
        if(failure==null||stage==Stage.UNKNOWN)return Code.UNKNOWN;
        if((stage==Stage.PROMPT_TEXT||stage==Stage.SYSTEM_TEXT)
                &&failure instanceof CharacterCodingException)return Code.TEXT_INVALID_UTF8;
        final String message;
        try{message=failure.getMessage();}
        catch(RuntimeException unreadable){return Code.UNKNOWN;}
        if(message==null||message.length()>128)return Code.UNKNOWN;
        if(stage==Stage.PROMPT_TEXT||stage==Stage.SYSTEM_TEXT) {
            if("original text missing or contains NUL".equals(message))return Code.TEXT_MISSING_OR_NUL;
            if("original text exceeds bound".equals(message))return Code.TEXT_TOO_LARGE;
            return Code.UNKNOWN;
        }
        if(stage==Stage.MEDIA_MARKER)
            return "reserved media marker supplied in original text".equals(message)
                    ?Code.RESERVED_MEDIA_MARKER:Code.UNKNOWN;
        if(stage!=Stage.CURRENT_FRAME)return Code.UNKNOWN;
        switch(message) {
            case "GENERAL_APP_ACTION_WINDOW_CHANGED": return Code.GENERAL_APP_ACTION_WINDOW_CHANGED;
            case "GENERAL_APP_AX_TEXT_BOUND": return Code.GENERAL_APP_AX_TEXT_BOUND;
            case "GENERAL_APP_FOCUSED_WINDOW_AMBIGUOUS": return Code.GENERAL_APP_FOCUSED_WINDOW_AMBIGUOUS;
            case "GENERAL_APP_LOWER_WINDOW_NOT_PASSIVE": return Code.GENERAL_APP_LOWER_WINDOW_NOT_PASSIVE;
            case "GENERAL_APP_OWNED_SCREENSHOT_DISPLAY_CHANGED": return Code.GENERAL_APP_OWNED_SCREENSHOT_DISPLAY_CHANGED;
            case "GENERAL_APP_OWNED_SCREENSHOT_GEOMETRY_REQUIRED": return Code.GENERAL_APP_OWNED_SCREENSHOT_GEOMETRY_REQUIRED;
            case "GENERAL_APP_PHYSICAL_DISPLAY_REFUSED": return Code.GENERAL_APP_PHYSICAL_DISPLAY_REFUSED;
            case "GENERAL_APP_ROOT_PACKAGE_OWNER": return Code.GENERAL_APP_ROOT_PACKAGE_OWNER;
            case "GENERAL_APP_ROOT_REFRESH_STALE": return Code.GENERAL_APP_ROOT_REFRESH_STALE;
            case "GENERAL_APP_ROOT_UNAVAILABLE": return Code.GENERAL_APP_ROOT_UNAVAILABLE;
            case "GENERAL_APP_ROOT_WINDOW_OWNER": return Code.GENERAL_APP_ROOT_WINDOW_OWNER;
            case "GENERAL_APP_SCREENSHOT_DISPLAY_OR_ROTATION_CHANGED": return Code.GENERAL_APP_SCREENSHOT_DISPLAY_OR_ROTATION_CHANGED;
            case "GENERAL_APP_SELECTED_WINDOW_GONE": return Code.GENERAL_APP_SELECTED_WINDOW_GONE;
            case "GENERAL_APP_TARGET_DISPLAY_NOT_OBSERVED": return Code.GENERAL_APP_TARGET_DISPLAY_NOT_OBSERVED;
            case "GENERAL_APP_TARGET_WINDOWS_EMPTY": return Code.GENERAL_APP_TARGET_WINDOWS_EMPTY;
            case "GENERAL_APP_TARGET_WINDOWS_UNAVAILABLE": return Code.GENERAL_APP_TARGET_WINDOWS_UNAVAILABLE;
            case "GENERAL_APP_VISUAL_GRAPH_CHANGED": return Code.GENERAL_APP_VISUAL_GRAPH_CHANGED;
            case "GENERAL_APP_VISUAL_OBSERVATION_EXPIRED": return Code.GENERAL_APP_VISUAL_OBSERVATION_EXPIRED;
            case "GENERAL_APP_VISUAL_OBSERVATION_RETIRED": return Code.GENERAL_APP_VISUAL_OBSERVATION_RETIRED;
            case "GENERAL_APP_VISUAL_TASK_CHANGED": return Code.GENERAL_APP_VISUAL_TASK_CHANGED;
            case "GENERAL_APP_WINDOWS_UNKNOWN": return Code.GENERAL_APP_WINDOWS_UNKNOWN;
            case "GENERAL_APP_WINDOW_CUSTODY": return Code.GENERAL_APP_WINDOW_CUSTODY;
            case "GENERAL_APP_WINDOW_ID_DUPLICATE": return Code.GENERAL_APP_WINDOW_ID_DUPLICATE;
            case "GENERAL_APP_WINDOW_OWNER_OR_TYPE": return Code.GENERAL_APP_WINDOW_OWNER_OR_TYPE;
            case "GENERAL_APP_WINDOW_READ_DEADLINE": return Code.GENERAL_APP_WINDOW_READ_DEADLINE;
            case "GENERAL_APP_WINDOW_SET_TOO_LARGE": return Code.GENERAL_APP_WINDOW_SET_TOO_LARGE;
            case "GENERAL_APP_WINDOW_SET_UNSUPPORTED": return Code.GENERAL_APP_WINDOW_SET_UNSUPPORTED;
            case "GENERAL_APP_WINDOW_TASK_SET_CHANGED": return Code.GENERAL_APP_WINDOW_TASK_SET_CHANGED;
            case "GENERAL_APP_WINDOW_TYPE_UNKNOWN": return Code.GENERAL_APP_WINDOW_TYPE_UNKNOWN;
            case "MANUAL_LOGIN_OWNER_CLOSED": return Code.MANUAL_LOGIN_OWNER_CLOSED;
            case "PROFILE_WINDOW_IDENTITY_INVALID": return Code.PROFILE_WINDOW_IDENTITY_INVALID;
            case "PROFILE_WINDOW_LIFETIME_INVALID": return Code.PROFILE_WINDOW_LIFETIME_INVALID;
            case "PROFILE_WINDOW_PROOF_STALE_OR_DIFFERENT": return Code.PROFILE_WINDOW_PROOF_STALE_OR_DIFFERENT;
            case "PROFILE_WINDOW_SCHEMA_INVALID": return Code.PROFILE_WINDOW_SCHEMA_INVALID;
            case "PROFILE_WINDOW_TARGET_MISMATCH": return Code.PROFILE_WINDOW_TARGET_MISMATCH;
            case "PROFILE_WINDOW_TASK_INVALID": return Code.PROFILE_WINDOW_TASK_INVALID;
            case "PROFILE_WINDOW_TRAILING_DATA": return Code.PROFILE_WINDOW_TRAILING_DATA;
            case "PROFILE_WINDOW_USER_MISMATCH": return Code.PROFILE_WINDOW_USER_MISMATCH;
            case "PROFILE_WINDOW_WIRE_INVALID": return Code.PROFILE_WINDOW_WIRE_INVALID;
            case "PROFILE_WINDOW_WIRE_NONCANONICAL": return Code.PROFILE_WINDOW_WIRE_NONCANONICAL;
            case "PROFILE_WINDOW_WIRE_TRUNCATED": return Code.PROFILE_WINDOW_WIRE_TRUNCATED;
            case "PUBLIC_SCOPE_APP_CROSSCHECK_INVALID": return Code.PUBLIC_SCOPE_APP_CROSSCHECK_INVALID;
            case "PUBLIC_SCOPE_APP_DISPLAY_INVALID": return Code.PUBLIC_SCOPE_APP_DISPLAY_INVALID;
            case "PUBLIC_SCOPE_CREDENTIALS_NOT_INSECURE": return Code.PUBLIC_SCOPE_CREDENTIALS_NOT_INSECURE;
            case "PUBLIC_SCOPE_CURRENT_USER_INVALID": return Code.PUBLIC_SCOPE_CURRENT_USER_INVALID;
            case "PUBLIC_SCOPE_DISPLAY_FLAGS_GROUP_INVALID": return Code.PUBLIC_SCOPE_DISPLAY_FLAGS_GROUP_INVALID;
            case "PUBLIC_SCOPE_DISPLAY_IDENTITY_INVALID": return Code.PUBLIC_SCOPE_DISPLAY_IDENTITY_INVALID;
            case "PUBLIC_SCOPE_LEASE_RETIRED": return Code.PUBLIC_SCOPE_LEASE_RETIRED;
            case "PUBLIC_SCOPE_LIFETIME_IDENTITY_CHANGED": return Code.PUBLIC_SCOPE_LIFETIME_IDENTITY_CHANGED;
            case "PUBLIC_SCOPE_LIVE_OWNER_MISSING": return Code.PUBLIC_SCOPE_LIVE_OWNER_MISSING;
            case "PUBLIC_SCOPE_PHYSICAL_DEVICE_IDENTITY_INVALID": return Code.PUBLIC_SCOPE_PHYSICAL_DEVICE_IDENTITY_INVALID;
            case "PUBLIC_SCOPE_READBACK_BINDING_INVALID": return Code.PUBLIC_SCOPE_READBACK_BINDING_INVALID;
            case "PUBLIC_SCOPE_READBACK_CLOCK_INVALID": return Code.PUBLIC_SCOPE_READBACK_CLOCK_INVALID;
            case "PUBLIC_SCOPE_READBACK_INVALID": return Code.PUBLIC_SCOPE_READBACK_INVALID;
            case "PUBLIC_SCOPE_READBACK_NONCANONICAL": return Code.PUBLIC_SCOPE_READBACK_NONCANONICAL;
            case "PUBLIC_SCOPE_READBACK_SCHEMA_SCOPE_INVALID": return Code.PUBLIC_SCOPE_READBACK_SCHEMA_SCOPE_INVALID;
            case "PUBLIC_SCOPE_READBACK_STALE": return Code.PUBLIC_SCOPE_READBACK_STALE;
            case "PUBLIC_SCOPE_READBACK_TIME_REVERSED": return Code.PUBLIC_SCOPE_READBACK_TIME_REVERSED;
            case "PUBLIC_SCOPE_READBACK_TRAILING_DATA": return Code.PUBLIC_SCOPE_READBACK_TRAILING_DATA;
            case "PUBLIC_SCOPE_READBACK_TRUNCATED": return Code.PUBLIC_SCOPE_READBACK_TRUNCATED;
            case "PUBLIC_SCOPE_REMOVAL_IME_INVALID": return Code.PUBLIC_SCOPE_REMOVAL_IME_INVALID;
            case "PUBLIC_SCOPE_REQUEST_REPLAY_OR_LIMIT": return Code.PUBLIC_SCOPE_REQUEST_REPLAY_OR_LIMIT;
            case "PUBLIC_SCOPE_RESPONSE_IDENTITY_CHANGED": return Code.PUBLIC_SCOPE_RESPONSE_IDENTITY_CHANGED;
            case "PUBLIC_SCOPE_ROOT_PRIVILEGES_REQUIRED": return Code.PUBLIC_SCOPE_ROOT_PRIVILEGES_REQUIRED;
            case "PUBLIC_SCOPE_RPC_PROVENANCE_INVALID": return Code.PUBLIC_SCOPE_RPC_PROVENANCE_INVALID;
            case "PUBLIC_SCOPE_WIRE_INVALID": return Code.PUBLIC_SCOPE_WIRE_INVALID;
            case "current frame has no live ownership check": return Code.NO_LIVE_FRAME_CHECK;
            case "profile response scope or operation differs": return Code.ROOT_RESPONSE_SCOPE_CHANGED;
            case "后台 socket 尚不可连接": return Code.ROOT_CONNECTION_UNAVAILABLE;
            case "后台动作已停止、租约已退休或原始截止时间已到；未发送请求": return Code.ROOT_REQUEST_CANCELLED;
            case "后台响应不是单个 JSON 对象": return Code.ROOT_RESPONSE_JSON_INVALID;
            case "后台响应状态未知": return Code.ROOT_RESPONSE_STATE_UNKNOWN;
            case "后台响应请求/会话标识不匹配": return Code.ROOT_RESPONSE_IDENTITY_CHANGED;
            case "后台响应长度越界": return Code.ROOT_RESPONSE_LENGTH;
            case "后台请求长度越界": return Code.ROOT_REQUEST_LENGTH;
            case "实验后台服务必须是真实root socket peer": return Code.ROOT_PEER_INVALID;
            case "应用选择方式已变化，本次任务未继续。": return Code.SELECTION_MODE_CHANGED;
            case "所选应用任务原租约已到期": return Code.ORIGINAL_TASK_EXPIRED;
            case "所选应用任务已停止或归属已变化": return Code.RUN_NOT_CURRENT;
            case "所选应用任务的服务或模型配置已变化": return Code.RUN_SERVICE_OR_MODEL_CHANGED;
            case "所选应用会话已停止或过期": return Code.RESOURCE_NOT_ACTIVE;
            case "所选应用后台屏幕身份不一致": return Code.OWNED_DISPLAY_INVALID;
            case "所选应用响应安装身份发生变化": return Code.RESPONSE_TARGET_CHANGED;
            case "所选应用响应屏幕身份发生变化": return Code.RESPONSE_DISPLAY_CHANGED;
            case "所选应用响应租约不可使用": return Code.RESPONSE_LEASE_INVALID;
            case "所选应用实际屏幕不一致": return Code.RESPONSE_DISPLAY_MISMATCH;
            case "所选应用请求截止时间不合法": return Code.RPC_DEADLINE_INVALID;
            default:return Code.UNKNOWN;
        }
    }
}
