# Appended to a private copy of the exact upstream root CMakeLists.txt.
# No Qualcomm SDK or Vulkan target is configured by this candidate.
find_package(OpenMP REQUIRED COMPONENTS C CXX)
find_package(Threads REQUIRED)
if(NOT ANDROID OR NOT ANDROID_ABI STREQUAL "arm64-v8a")
    message(FATAL_ERROR "Hepta candidate requires Android arm64-v8a")
endif()
if(GGML_HEXAGON OR GGML_VULKAN OR GGML_BACKEND_DL OR NOT GGML_OPENMP_ENABLED)
    message(FATAL_ERROR "Hepta candidate backend configuration differs")
endif()

add_library(hepta-official-hexagon SHARED IMPORTED GLOBAL)
set_target_properties(hepta-official-hexagon PROPERTIES
    IMPORTED_LOCATION "${HEPTA_ROOT}/lib/libm511-hexagon.so"
    IMPORTED_SONAME "libm511-hexagon.so"
    INTERFACE_LINK_LIBRARIES ggml-base)
target_compile_definitions(ggml PRIVATE GGML_USE_HEXAGON)
target_link_libraries(ggml PUBLIC hepta-official-hexagon)

set(_hepta_targets ggml-base ggml-cpu ggml llama llama-common omni mtmd)
set(_hepta_names m511-base m511-cpu m511 m511a m511a-common m511o m511t)
list(LENGTH _hepta_targets _hepta_count)
math(EXPR _hepta_last "${_hepta_count}-1")
foreach(_index RANGE ${_hepta_last})
    list(GET _hepta_targets ${_index} _target)
    list(GET _hepta_names ${_index} _name)
    set_property(TARGET ${_target} PROPERTY VERSION)
    set_property(TARGET ${_target} PROPERTY SOVERSION)
    set_target_properties(${_target} PROPERTIES
        OUTPUT_NAME "${_name}"
        LIBRARY_OUTPUT_DIRECTORY "${HEPTA_ROOT}/lib"
        BUILD_RPATH "$ORIGIN"
        INSTALL_RPATH "$ORIGIN"
        BUILD_WITH_INSTALL_RPATH TRUE)
    target_link_options(${_target} PRIVATE
        "-Wl,--no-undefined" "-Wl,--gc-sections" "-Wl,-z,max-page-size=16384")
endforeach()

set(_hepta_worker "${HEPTA_ROOT}/hepta-source/native/runtime-candidates/minicpm5-moe15b")
set(_hepta_bridge "${HEPTA_ROOT}/hepta-source/native/vlm-worker/native")
add_executable(hepta_minicpm5_moe15b_runner
    "${_hepta_worker}/controller-runtime.cpp"
    "${_hepta_worker}/mini5-worker.cpp"
    "${_hepta_bridge}/generation-bridge.c")
set_target_properties(hepta_minicpm5_moe15b_runner PROPERTIES
    OUTPUT_NAME libhepta_minicpm5_moe15b_runner SUFFIX .so
    RUNTIME_OUTPUT_DIRECTORY "${HEPTA_ROOT}/lib"
    POSITION_INDEPENDENT_CODE TRUE
    BUILD_RPATH "$ORIGIN" INSTALL_RPATH "$ORIGIN" BUILD_WITH_INSTALL_RPATH TRUE)
target_compile_features(hepta_minicpm5_moe15b_runner PRIVATE c_std_11 cxx_std_17)
target_compile_definitions(hepta_minicpm5_moe15b_runner PRIVATE _GNU_SOURCE=1 LLAMA_SHARED LLAMA_BUILD)
target_compile_options(hepta_minicpm5_moe15b_runner PRIVATE -O2 -ffunction-sections -fdata-sections)
target_include_directories(hepta_minicpm5_moe15b_runner PRIVATE
    "${_hepta_worker}" "${_hepta_bridge}" "${HEPTA_ROOT}/generated"
    "${CMAKE_CURRENT_SOURCE_DIR}"
    "${CMAKE_CURRENT_SOURCE_DIR}/Android-App/MobiInfer-Android/app/src/main/cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/vendor/nlohmann"
    "${CMAKE_CURRENT_SOURCE_DIR}/include" "${CMAKE_CURRENT_SOURCE_DIR}/src"
    "${CMAKE_CURRENT_SOURCE_DIR}/ggml/include" "${CMAKE_CURRENT_SOURCE_DIR}/ggml/src"
    "${CMAKE_CURRENT_SOURCE_DIR}/vendor" "${CMAKE_CURRENT_SOURCE_DIR}/common"
    "${CMAKE_CURRENT_SOURCE_DIR}/tools/server" "${CMAKE_CURRENT_SOURCE_DIR}/tools/mtmd"
    "${CMAKE_CURRENT_SOURCE_DIR}/tools/omni" "${CMAKE_CURRENT_SOURCE_DIR}/tools/omni/voxcpm2")
target_link_options(hepta_minicpm5_moe15b_runner PRIVATE
    -pie "-Wl,--no-undefined" "-Wl,--no-allow-shlib-undefined"
    "-Wl,--no-as-needed" "-Wl,--gc-sections" "-Wl,-z,max-page-size=16384")
target_link_libraries(hepta_minicpm5_moe15b_runner PRIVATE
    server-context llama-common llama omni mtmd ggml ggml-cpu ggml-base
    hepta-official-hexagon OpenMP::OpenMP_CXX Threads::Threads dl log m)
