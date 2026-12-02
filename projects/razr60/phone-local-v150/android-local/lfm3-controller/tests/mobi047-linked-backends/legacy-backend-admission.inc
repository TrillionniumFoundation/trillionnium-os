    // Exact version-isolated names: never scan the flat APK directory and
    // accidentally load GenieX's different GGML ABI.
    if (!ggml_backend_load((options.runtime_directory + "/libm047-cpu.so").c_str()) ||
        !ggml_backend_load((options.runtime_directory + "/libm047-hexagon.so").c_str()))
        throw std::runtime_error("fixed MobiInfer backend could not be loaded");
    auto htp0 = ggml_backend_dev_by_name("HTP0");
    auto htp1 = ggml_backend_dev_by_name("HTP1");
    if (!htp0 || !htp1) throw std::runtime_error("both pinned 8 Elite HTP logical sessions are required; no CPU fallback");
