#ifndef HEPTA_GENIEX013_BOOTSTRAP_H
#define HEPTA_GENIEX013_BOOTSTRAP_H
/* v79-only comparison controls; never inherit ambient Hexagon engine choices.
 * The SDK stores these values, then the llama_cpp plugin constructor applies
 * them before backend initialization. Configure before loading that plugin.
 */
#include <inttypes.h>
#include <stdbool.h>
#include <stdio.h>
#include "vendor/geniex.h"
#ifndef HEPTA_GENIEX013_MM_SELECT
#error "Select one explicit reviewed matmul comparison mode"
#endif
#if HEPTA_GENIEX013_MM_SELECT != 2 && HEPTA_GENIEX013_MM_SELECT != 3
#error "Only FP16 HMX and W8A8 HMX candidates are defined"
#endif
static const geniex_LlamaCppHexagonConfig hepta_hexagon_requested = {
    .mm_select = HEPTA_GENIEX013_MM_SELECT, .mm_fwht = 0, .fa_select = 2
};
static geniex_LlamaCppHexagonConfig hepta_hexagon_observed = {-1, -1, -1};
static int32_t hepta_hexagon_set_rc = GENIEX_ERROR_COMMON_NOT_INITIALIZED;
static int32_t hepta_hexagon_get_rc = GENIEX_ERROR_COMMON_NOT_INITIALIZED;
static bool hepta_hexagon_configured;

static int hepta_geniex013_configure_hexagon(void) {
    if (hepta_hexagon_configured) return 78;
    hepta_hexagon_set_rc = geniex_set_llama_cpp_hexagon_config(&hepta_hexagon_requested);
    if (hepta_hexagon_set_rc != GENIEX_SUCCESS) {
        fprintf(stderr, "HEPTA_GENIEX013_HEXAGON setter_rc=%" PRId32 "\n", hepta_hexagon_set_rc);
        return 78;
    }
    hepta_hexagon_get_rc = geniex_get_llama_cpp_hexagon_config(&hepta_hexagon_observed);
    if (hepta_hexagon_get_rc != GENIEX_SUCCESS ||
            hepta_hexagon_observed.mm_select != hepta_hexagon_requested.mm_select ||
            hepta_hexagon_observed.mm_fwht != hepta_hexagon_requested.mm_fwht ||
            hepta_hexagon_observed.fa_select != hepta_hexagon_requested.fa_select) {
        fprintf(stderr, "HEPTA_GENIEX013_HEXAGON readback_refused getter_rc=%" PRId32
                " mm=%" PRId32 " fwht=%" PRId32 " fa=%" PRId32 "\n", hepta_hexagon_get_rc,
                hepta_hexagon_observed.mm_select, hepta_hexagon_observed.mm_fwht, hepta_hexagon_observed.fa_select);
        return 78;
    }
    hepta_hexagon_configured = true;
    fprintf(stderr, "HEPTA_GENIEX013_HEXAGON configured_before_plugin=true mm=%" PRId32
            " fwht=%" PRId32 " fa=%" PRId32 " setter_rc=%" PRId32 " getter_rc=%" PRId32 "\n",
            hepta_hexagon_observed.mm_select, hepta_hexagon_observed.mm_fwht, hepta_hexagon_observed.fa_select,
            hepta_hexagon_set_rc, hepta_hexagon_get_rc);
    return 0;
}

static void hepta_write_hexagon_engine_contract(FILE *f) {
    fprintf(f, "\"hexagon_engine_config\":{\"schema\":\"hepta.geniex013.engine-readback.v1\","
            "\"configured_before_plugin\":%s,\"mm_select\":%" PRId32 ",\"mm_fwht\":%" PRId32
            ",\"fa_select\":%" PRId32 ",\"set_rc\":%" PRId32 ",\"get_rc\":%" PRId32
            ",\"device_execution_proven_by_readback\":false},",
            hepta_hexagon_configured ? "true" : "false", hepta_hexagon_observed.mm_select,
            hepta_hexagon_observed.mm_fwht, hepta_hexagon_observed.fa_select,
            hepta_hexagon_set_rc, hepta_hexagon_get_rc);
}
#endif
