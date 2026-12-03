#!/system/bin/sh
# One native inference process; no Activity, input, service, config or lease calls.
# Arguments: native_dir app_data request_dir model_profile model_path compute ctx rss_limit_kb min_available_kb
set -u
umask 077
[ "$#" -eq 9 ] || exit 64
native_dir=$1
app_data=$2
request_dir=$3
model_profile=$4
model_path=$5
compute=$6
context=$7
rss_limit=$8
min_available=$9
case "$native_dir" in /data/app/*/lib/arm64) ;; *) exit 64;; esac
case "$request_dir" in "$app_data"/cache/inference-review-*/*) ;; *) exit 64;; esac
case "$model_path" in "$app_data"/files/model/*.gguf) ;; *) exit 64;; esac
case "$compute" in npu|gpu) ;; *) exit 64;; esac
case "$context" in 4096|8192) ;; *) exit 64;; esac
request_id=${request_dir##*/}
[ "${#request_id}" -eq 32 ] || exit 64
case "$request_id" in *[!0-9a-f]*) exit 64;; esac
[ -f "$model_path" ] && [ -x "$native_dir/libhepta_local_runner.so" ] || exit 66
[ -f "$request_dir/prompt.txt" ] && [ -f "$request_dir/system.txt" ] && [ -f "$request_dir/grammar.gbnf" ] || exit 66
[ ! -e "$request_dir/native-result.json" ] && [ ! -e "$request_dir/raw-text.txt" ] || exit 73
cd "$request_dir" || exit 74

available_kb() {
    while read -r k v rest; do
        if [ "$k" = MemAvailable: ]; then printf '%s\n' "$v"; return 0; fi
    done < /proc/meminfo
    return 1
}
clock_s() {
    clock_value=$(date +%s) || return 1
    case "$clock_value" in ''|*[!0-9]*) return 1;; esac
    [ "$clock_value" -gt 0 ] || return 1
    printf '%s\n' "$clock_value"
}
process_start() {
    [ -r "/proc/$1/stat" ] || return 1
    IFS= read -r line < "/proc/$1/stat" || return 1
    set -- ${line##*) }
    [ "$#" -ge 20 ] || return 1
    shift 19
    printf '%s\n' "$1"
}
process_rss() {
    [ -r "/proc/$1/status" ] || return 1
    while read -r k v rest; do
        if [ "$k" = VmRSS: ]; then printf '%s\n' "$v"; return 0; fi
    done < "/proc/$1/status"
    printf '0\n'
}
initial_available=$(available_kb) || exit 74
[ "$initial_available" -ge "$min_available" ] || { printf 'insufficient_initial_available_kb=%s\n' "$initial_available" >&2; exit 75; }
parent_start=$(process_start "$$") || { printf 'refused_unreadable_own_process_identity\n' >&2; exit 74; }
started=$(clock_s) || { printf 'refused_unreadable_clock\n' >&2; exit 74; }
ulimit -c 0 || exit 74
ulimit -t 300 || exit 74
ulimit -f 65536 || exit 74
# RLIMIT_AS is deliberately not used: Hexagon/OpenCL virtual mappings are not RSS.
unset GENIEX_QAIRT_LIB
if [ -n "${HEPTA_WORKER_SCOPE_REQUIRED+x}${HEPTA_WORKER_SCOPE_TASK+x}${HEPTA_WORKER_SCOPE_GENERATION+x}${HEPTA_WORKER_SCOPE_TOKEN+x}${HEPTA_WORKER_SCOPE_PARENT_START+x}${HEPTA_WORKER_SCOPE_BOOT+x}" ]; then
    printf 'refused_inherited_worker_scope: independent smoke requires an untagged run-as parent\n' >&2
    exit 78
fi
soc_model=$(getprop ro.soc.model) || exit 78
[ "$soc_model" = SM8750 ] || { printf 'refused_unexpected_soc=%s\n' "$soc_model" >&2; exit 78; }
[ -f "$native_dir/libggml-htp-v79.so" ] || exit 78
case "${GGML_HEXAGON_ARCH-79}" in 79|v79|V79) ;; *) printf 'refused_conflicting_hexagon_arch\n' >&2; exit 78;; esac
if [ "${GGML_HEXAGON_LIBHTP_DIR-$native_dir}" != "$native_dir" ]; then
    printf 'refused_conflicting_hexagon_library_directory\n' >&2
    exit 78
fi
kernel_cache=
native_loader_path="$native_dir"
if [ "$compute" = npu ]; then
    [ -f "$request_dir/prepare_curated_driver_copies.sh" ] || exit 66
    sh "$request_dir/prepare_curated_driver_copies.sh" "$app_data" "$request_dir" > "$request_dir/driver-preparation.txt" || exit 78
    native_loader_path="$native_dir:$request_dir/vendor-driver-copies"
fi
if [ "$compute" = gpu ]; then
    mkdir "$request_dir/opencl-cache" || exit 74
    kernel_cache="$request_dir/opencl-cache"
    native_loader_path="$native_dir:/vendor/lib64"
fi
# These loader/backend variables belong only to the native child. Never export
# them into this observer shell: bundled libbase.so can break system utilities.
LD_LIBRARY_PATH="$native_loader_path" \
ADSP_LIBRARY_PATH="$native_dir;/vendor/lib/rfsa/adsp;/system/lib/rfsa/adsp;/dsp" \
HEPTA_LOCAL_NATIVE_LIB_DIR="$native_dir" \
GENIEX_PLUGIN_PATH="$native_dir" \
GGML_HEXAGON_ARCH=79 \
GGML_HEXAGON_LIBHTP_DIR="$native_dir" \
GGML_OPENCL_KERNEL_CACHE_DIR="$kernel_cache" \
"$native_dir/libhepta_local_runner.so" \
    --expected-parent-pid "$$" \
    --model-profile "$model_profile" \
    --request-id "$request_id" --mode llm --runtime llama_cpp --compute "$compute" \
    --model "$model_path" --prompt-file "$request_dir/prompt.txt" \
    --system-file "$request_dir/system.txt" --grammar-file "$request_dir/grammar.gbnf" \
    --result-file "$request_dir/native-result.json" --text-file "$request_dir/raw-text.txt" \
    --ctx-size "$context" --max-tokens 256 --threads 4 --timeout-ms 120000 --log-level debug \
    > "$request_dir/stdout.log" 2> "$request_dir/stderr.log" &
worker_pid=$!
worker_start=$(process_start "$worker_pid" 2>/dev/null) || worker_start=
same_worker() {
    [ -n "$worker_start" ] || return 1
    current_start=$(process_start "$worker_pid" 2>/dev/null) || return 1
    [ "$current_start" = "$worker_start" ]
}
abort_own_worker() {
    if same_worker; then kill -TERM "$worker_pid" 2>/dev/null || :; fi
    tries=0
    while same_worker && [ "$tries" -lt 10 ]; do sleep 1; tries=$((tries+1)); done
    if same_worker; then kill -KILL "$worker_pid" 2>/dev/null || :; fi
}
trap 'abort_own_worker; wait "$worker_pid" 2>/dev/null; exit 130' INT TERM HUP
reason=normal
peak_rss=0
minimum_available=$initial_available
printf 'elapsed_s\trss_kb\tavailable_kb\n' > "$request_dir/resources.tsv"
while same_worker; do
    now=$(clock_s) || { reason=clock_unreadable; abort_own_worker; break; }
    if [ "$now" -lt "$started" ]; then reason=clock_moved_backward; abort_own_worker; break; fi
    rss=$(process_rss "$worker_pid" 2>/dev/null) || rss=0
    available=$(available_kb) || { reason=meminfo_unreadable; abort_own_worker; break; }
    [ "$rss" -le "$peak_rss" ] || peak_rss=$rss
    [ "$available" -ge "$minimum_available" ] || minimum_available=$available
    elapsed=$((now-started))
    printf '%s\t%s\t%s\n' "$elapsed" "$rss" "$available" >> "$request_dir/resources.tsv"
    if [ "$elapsed" -ge 135 ]; then reason=wall_limit; abort_own_worker; break; fi
    if [ "$rss" -gt "$rss_limit" ]; then reason=rss_limit; abort_own_worker; break; fi
    if [ "$available" -lt 2097152 ]; then reason=available_memory_floor; abort_own_worker; break; fi
    sleep 1
done
wait "$worker_pid"
exit_code=$?
trap - INT TERM HUP
remaining=false
if same_worker; then remaining=true; fi
wall_seconds=null
if finished=$(clock_s); then
    if [ "$finished" -ge "$started" ]; then wall_seconds=$((finished-started)); else reason=clock_moved_backward; fi
else
    reason=clock_unreadable
fi
printf '{"schema":"hepta.inference-only.external-observer.v1","pid":%s,"start_ticks":"%s","wait_exit_code":%s,"same_process_remaining":%s,"monitor_reason":"%s","clock_source":"date_realtime_seconds","monotonic_wall_verified_by_this_shell":false,"wall_seconds":%s,"peak_rss_kb":%s,"min_available_kb":%s,"soc_model":"SM8750","hexagon_arch_override":79,"actions_dispatched":0}\n' \
    "$worker_pid" "$worker_start" "$exit_code" "$remaining" "$reason" "$wall_seconds" "$peak_rss" "$minimum_available" > "$request_dir/observer.json"
cat "$request_dir/observer.json"
[ "$exit_code" -eq 0 ] && [ "$remaining" = false ] && [ "$reason" = normal ]
