#ifndef HEPTA_PREFILL_OPLOWER0_TRIAGE_H
#define HEPTA_PREFILL_OPLOWER0_TRIAGE_H
/* Separate one-shot diagnostic worker: GDN1 plus root-lowering disabled.
 * This environment readback is not proof of hardware execution or all-F32 math.
 * Keep the original production/GDN1/GDN2 workers and their headers unchanged.
 */
#include <stdbool.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#if !defined(HEPTA_PREFILL_GDN_SELECT) || HEPTA_PREFILL_GDN_SELECT != 1
#error "This separate diagnostic worker requires exactly GDN1"
#endif
#if !defined(HEPTA_PREFILL_OPLOWER_SELECT) || HEPTA_PREFILL_OPLOWER_SELECT != 0
#error "This separate diagnostic worker requires exactly OPLOWER=0"
#endif

extern char **environ;
static bool hepta_prefill_gdn_checked;
static bool hepta_prefill_gdn_applied;
static bool hepta_prefill_no_inherited_engine_controls;
static int hepta_prefill_oplower_set_rc = -1;
static int hepta_prefill_oplower_before_plugin = -2;

static int hepta_prefill_control_choice(const char *value) {
    if (!value) return -2;
    if (!strcmp(value, "0")) return 0;
    if (!strcmp(value, "1")) return 1;
    if (!strcmp(value, "2")) return 2;
    return -1;
}

static int hepta_prefill_gdn_prepare(bool enabled, bool cpu, const char *case_id,
        bool warm, bool owned_once, bool hexagon_already_configured,
        const char *model_profile) {
    /* This new binary is never an ordinary, warm, CPU, or variable-batch route. */
    if (!enabled || hepta_prefill_gdn_checked) return 78;
    hepta_prefill_gdn_checked = true;
    if (cpu || warm || !owned_once || hexagon_already_configured || !case_id ||
            strcmp(case_id, "htp-default") || !model_profile ||
            strcmp(model_profile, "qwen3.5-4b-q4_0")) {
        fputs("HEPTA_PREFILL_OPLOWER0_REFUSED diagnostic boundary\n", stderr);
        return 78;
    }
    /* Reject ambient controls, including values equal to this experiment.
     * Do not erase or silently override a caller's engine configuration.
     */
    for (char **entry = environ; entry && *entry; ++entry) {
        if (!strncmp(*entry, "GGML_", 5) || !strncmp(*entry, "LLAMA_", 6)) {
            fputs("HEPTA_PREFILL_OPLOWER0_REFUSED inherited engine control\n", stderr);
            return 78;
        }
    }
    if (getenv("GGML_HEXAGON_GDN_SELECT") || getenv("GGML_HEXAGON_SSM_SELECT") ||
            getenv("GGML_HEXAGON_OPLOWER")) return 78;
    hepta_prefill_no_inherited_engine_controls = true;
    if (setenv("GGML_HEXAGON_GDN_SELECT", "1", 0) != 0) {
        fputs("HEPTA_PREFILL_OPLOWER0_REFUSED GDN setter\n", stderr);
        return 78;
    }
    hepta_prefill_oplower_set_rc = setenv("GGML_HEXAGON_OPLOWER", "0", 0);
    if (hepta_prefill_oplower_set_rc != 0) {
        fputs("HEPTA_PREFILL_OPLOWER0_REFUSED OPLOWER setter\n", stderr);
        return 78;
    }
    int gdn = hepta_prefill_control_choice(getenv("GGML_HEXAGON_GDN_SELECT"));
    hepta_prefill_oplower_before_plugin =
            hepta_prefill_control_choice(getenv("GGML_HEXAGON_OPLOWER"));
    if (gdn != 1 || hepta_prefill_oplower_before_plugin != 0 ||
            getenv("GGML_HEXAGON_SSM_SELECT")) {
        fputs("HEPTA_PREFILL_OPLOWER0_REFUSED environment readback\n", stderr);
        return 78;
    }
    hepta_prefill_gdn_applied = true;
    fputs("HEPTA_PREFILL_OPLOWER0 configured_before_plugin=true gdn_select=1 "
            "oplower=0 ssm_unchanged=true device_execution_proven=false\n", stderr);
    return 0;
}

static void hepta_prefill_write_control_value(FILE *file, int value) {
    if (value == -2) fputs("null", file);
    else fprintf(file, "%d", value);
}

static void hepta_prefill_gdn_write_contract(FILE *file) {
    /* Read the environment again at export: a later mutation cannot acquire
     * a successful App receipt merely because initial preparation succeeded.
     */
    int gdn = hepta_prefill_control_choice(getenv("GGML_HEXAGON_GDN_SELECT"));
    int lower = hepta_prefill_control_choice(getenv("GGML_HEXAGON_OPLOWER"));
    int ssm = hepta_prefill_control_choice(getenv("GGML_HEXAGON_SSM_SELECT"));
    fprintf(file, "\"operator_triage\":{\"schema\":\"hepta.prefill-gdn-oplower-environment.v1\","
            "\"build_gdn_select\":1,\"checked\":%s,\"applied_before_plugin\":%s,"
            "\"gdn_select_readback\":", hepta_prefill_gdn_checked ? "true" : "false",
            hepta_prefill_gdn_applied ? "true" : "false");
    hepta_prefill_write_control_value(file, gdn);
    fputs(",\"previous_gdn_select\":null,\"unchanged_ssm_environment\":", file);
    hepta_prefill_write_control_value(file, ssm);
    fprintf(file, ",\"ssm_source_default_when_unset\":2,\"ssm_environment_modified\":false,"
            "\"mm_fwht_fa_modified_by_this_patch\":false,\"device_execution_proven\":false,"
            "\"build_oplower_select\":0,\"previous_oplower\":null,\"oplower_set_rc\":%d,"
            "\"oplower_readback_before_plugin\":", hepta_prefill_oplower_set_rc);
    hepta_prefill_write_control_value(file, hepta_prefill_oplower_before_plugin);
    fputs(",\"oplower_readback_at_metadata\":", file);
    hepta_prefill_write_control_value(file, lower);
    fprintf(file, ",\"oplower_source_default_when_unset\":1,"
            "\"inherited_engine_overrides_rejected\":%s},",
            hepta_prefill_no_inherited_engine_controls ? "true" : "false");
}
#endif
