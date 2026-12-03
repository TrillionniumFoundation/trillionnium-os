#!/system/bin/sh
# REVIEW CANDIDATE ONLY: device-local copies for one independent debugger smoke.
# No Activity, service, inference, system/vendor write, or policy change.
# Arguments: app_data request_dir. Root must review and execute explicitly.
set -u
umask 077
[ "$#" -eq 2 ] || exit 64
app_data=$1
request_dir=$2
case "$app_data" in
    /data/user/0/org.trillionnium.hepta.local|/data/data/org.trillionnium.hepta.local) ;;
    *) exit 64 ;;
esac
case "$request_dir" in "$app_data"/cache/inference-review-*/*) ;; *) exit 64;; esac
request_id=${request_dir##*/}
[ "${#request_id}" -eq 32 ] || exit 64
case "$request_id" in *[!0-9a-f]*) exit 64;; esac
[ -d "$request_dir" ] && [ ! -L "$request_dir" ] || exit 66
[ -z "${LD_LIBRARY_PATH-}${LD_PRELOAD-}${LD_AUDIT-}${LD_CONFIG_FILE-}" ] || exit 78
if [ -n "${HEPTA_WORKER_SCOPE_REQUIRED+x}${HEPTA_WORKER_SCOPE_TASK+x}${HEPTA_WORKER_SCOPE_GENERATION+x}${HEPTA_WORKER_SCOPE_TOKEN+x}${HEPTA_WORKER_SCOPE_PARENT_START+x}${HEPTA_WORKER_SCOPE_BOOT+x}" ]; then
    printf 'refused_inherited_worker_scope\n' >&2
    exit 78
fi
verify_file() {
    check_path=$1; check_bytes=$2; check_sha=$3
    [ -f "$check_path" ] && [ -r "$check_path" ] || return 1
    check_size=$(wc -c < "$check_path") || return 1
    [ "$check_size" -eq "$check_bytes" ] || return 1
    check_line=$(sha256sum "$check_path") || return 1
    [ "${check_line%% *}" = "$check_sha" ] || return 1
}
verify_file /vendor/lib64/libOpenCL.so 87504 cd35cf1ecbfb2053e45566421aa605f819b69ceb5264706ed4feb15bed0942f9 || exit 78
verify_file /vendor/lib64/libcdsprpc.so 497592 9390cfd0d98e6b98ab3d08c79bd7d348613b1b9bb6b48278fc246d7a0ee8852c || exit 78
verify_file /vendor/lib64/libvmmem.so 68672 834938f12eeb8828d396acfa980381bad52d85054ecb7bf1f7c29dc41e7cf6d1 || exit 78
verify_file /vendor/lib64/vendor.qti.hardware.dsp-V1-ndk.so 85712 0fdf6af8c3c121b078989463e9669a448ea2fea3293769212591e80c74e7edbe || exit 78
# System libraries remain device-owned and are never copied or linked here.
for name in libhidlbase.so libhardware.so libutils.so libbinder_ndk.so \
    libcutils.so libdmabufheap.so libbase.so libc++.so \
    android.hardware.common-V2-ndk.so libbinder.so libvndksupport.so
do
    [ -f "/system/lib64/$name" ] && [ -r "/system/lib64/$name" ] || exit 78
done
drivers="$request_dir/vendor-driver-copies"
[ ! -e "$drivers" ] && [ ! -L "$drivers" ] || exit 73
mkdir "$drivers" || exit 74
manifest="$drivers/driver-copy-manifest.tsv"
(set -C; printf "name\tbytes\tverified_source_and_copy_sha256\n" > "$manifest") || exit 74
copy_driver() {
    driver_name=$1; driver_bytes=$2; driver_sha=$3
    driver_source="/vendor/lib64/$driver_name"
    driver_copy="$drivers/$driver_name"
    [ ! -e "$driver_copy" ] && [ ! -L "$driver_copy" ] || return 1
    (set -C; cat "$driver_source" > "$driver_copy") || return 1
    [ -f "$driver_copy" ] && [ ! -L "$driver_copy" ] || return 1
    chmod 0400 "$driver_copy" || return 1
    verify_file "$driver_copy" "$driver_bytes" "$driver_sha" || return 1
    verify_file "$driver_source" "$driver_bytes" "$driver_sha" || return 1
    printf '%s\t%s\t%s\n' "$driver_name" "$driver_bytes" "$driver_sha" >> "$manifest" || return 1
}
copy_driver libOpenCL.so 87504 cd35cf1ecbfb2053e45566421aa605f819b69ceb5264706ed4feb15bed0942f9 || exit 78
copy_driver libcdsprpc.so 497592 9390cfd0d98e6b98ab3d08c79bd7d348613b1b9bb6b48278fc246d7a0ee8852c || exit 78
copy_driver libvmmem.so 68672 834938f12eeb8828d396acfa980381bad52d85054ecb7bf1f7c29dc41e7cf6d1 || exit 78
copy_driver vendor.qti.hardware.dsp-V1-ndk.so 85712 0fdf6af8c3c121b078989463e9669a448ea2fea3293769212591e80c74e7edbe || exit 78
chmod 0400 "$manifest" || exit 74
chmod 0500 "$drivers" || exit 74
printf '%s\n' "$drivers"
# Next, root selects only this normal child search path in its runner:
# LD_LIBRARY_PATH="$native_dir:$request_dir/vendor-driver-copies"
# No LD_PRELOAD/LD_CONFIG_FILE. No automatic alternative after any denial.
# Keep model/fixture/context/threads/arch/backend/timeout unchanged from v5/v7.
# This proves at most the run-as context; ordinary App-context needs its own test.

