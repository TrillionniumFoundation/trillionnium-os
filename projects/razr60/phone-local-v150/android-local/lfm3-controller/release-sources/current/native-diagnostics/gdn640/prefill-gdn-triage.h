#ifndef HEPTA_PREFILL_GDN_TRIAGE_H
#define HEPTA_PREFILL_GDN_TRIAGE_H
/* Isolated, compile-time A/B control for the existing one-shot diagnostic.
 * This is not a business default and does not prove a device kernel executed.
 * The pinned backend reads GDN_SELECT during initialization. Set it before
 * loading the llama_cpp plugin, while leaving MM/FWHT/FA and SSM unchanged.
 */
#include <stdbool.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#ifndef HEPTA_PREFILL_GDN_SELECT
#error "Select exactly one reviewed prefill GDN diagnostic variant"
#endif
#if HEPTA_PREFILL_GDN_SELECT == 1
#define HEPTA_PREFILL_GDN_TEXT "1"
#elif HEPTA_PREFILL_GDN_SELECT == 2
#define HEPTA_PREFILL_GDN_TEXT "2"
#else
#error "Only GDN HVX (1) and HMX-eligible control (2) are reviewed"
#endif

static bool hepta_prefill_gdn_checked;
static bool hepta_prefill_gdn_applied;
static int hepta_prefill_gdn_previous = -2;
static int hepta_prefill_ssm_previous = -2;

static int hepta_prefill_gdn_choice(const char *v) {
    if (!v) return -2;
    if (!strcmp(v, "0")) return 0;
    if (!strcmp(v, "1")) return 1;
    if (!strcmp(v, "2")) return 2;
    return -1;
}

static int hepta_prefill_gdn_prepare(bool enabled, bool cpu, const char *case_id,
        bool warm, bool owned_once, bool hexagon_already_configured,
        const char *model_profile) {
    /* Ordinary invocations do not even inspect or modify these variables. */
    if (!enabled) return 0;
    if (hepta_prefill_gdn_checked) return 78;
    hepta_prefill_gdn_checked = true;
    if (warm || !owned_once || hexagon_already_configured || !case_id ||
            !model_profile || strcmp(model_profile, "qwen3.5-4b-q4_0")) {
        fputs("HEPTA_PREFILL_GDN_REFUSED diagnostic boundary\n", stderr);
        return 78;
    }
    if (cpu) {
        if (strcmp(case_id, "cpu")) return 78;
        return 0;
    }
    if (strcmp(case_id, "htp-default") && strcmp(case_id, "htp16") &&
            strcmp(case_id, "htp31") && strcmp(case_id, "htp32")) return 78;
    hepta_prefill_gdn_previous = hepta_prefill_gdn_choice(getenv("GGML_HEXAGON_GDN_SELECT"));
    hepta_prefill_ssm_previous = hepta_prefill_gdn_choice(getenv("GGML_HEXAGON_SSM_SELECT"));
    /* Reject an unrecognized ambient value. SSM is not this experiment's knob. */
    if (hepta_prefill_gdn_previous == -1 ||
            (hepta_prefill_ssm_previous != -2 && hepta_prefill_ssm_previous != 2)) {
        fputs("HEPTA_PREFILL_GDN_REFUSED ambient controls\n", stderr);
        return 78;
    }
    if (setenv("GGML_HEXAGON_GDN_SELECT", HEPTA_PREFILL_GDN_TEXT, 1) != 0) {
        fputs("HEPTA_PREFILL_GDN_REFUSED environment setter\n", stderr);
        return 78;
    }
    const char *readback = getenv("GGML_HEXAGON_GDN_SELECT");
    if (!readback || strcmp(readback, HEPTA_PREFILL_GDN_TEXT)) {
        fputs("HEPTA_PREFILL_GDN_REFUSED environment readback\n", stderr);
        return 78;
    }
    hepta_prefill_gdn_applied = true;
    fprintf(stderr, "HEPTA_PREFILL_GDN configured_before_plugin=true gdn_select=%d "
            "ssm_unchanged=true device_execution_proven=false\n", HEPTA_PREFILL_GDN_SELECT);
    return 0;
}

static void hepta_prefill_gdn_write_contract(FILE *f) {
    fprintf(f, "\"operator_triage\":{\"schema\":\"hepta.prefill-gdn-environment.v1\","
            "\"build_gdn_select\":%d,\"checked\":%s,\"applied_before_plugin\":%s,"
            "\"gdn_select_readback\":", HEPTA_PREFILL_GDN_SELECT,
            hepta_prefill_gdn_checked ? "true" : "false",
            hepta_prefill_gdn_applied ? "true" : "false");
    if (hepta_prefill_gdn_applied) fprintf(f, "%d", HEPTA_PREFILL_GDN_SELECT);
    else fputs("null", f);
    fputs(",\"previous_gdn_select\":", f);
    if (hepta_prefill_gdn_previous >= 0) fprintf(f, "%d", hepta_prefill_gdn_previous);
    else fputs("null", f);
    fputs(",\"unchanged_ssm_environment\":", f);
    if (hepta_prefill_ssm_previous >= 0) fprintf(f, "%d", hepta_prefill_ssm_previous);
    else fputs("null", f);
    fputs(",\"ssm_source_default_when_unset\":2,\"ssm_environment_modified\":false,"
            "\"mm_fwht_fa_modified_by_this_patch\":false,"
            "\"device_execution_proven\":false},", f);
}
#endif
