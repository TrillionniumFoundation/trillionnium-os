#pragma once

#include <cstddef>
#include <cstdint>
#include <cstdlib>
#include <limits>
#include <memory>
#include <stdexcept>

namespace llama_moe {

// Own the final O_DIRECT allocation as well as intermediate growth allocations.
// A thread_local instance releases its buffer when a temporary reader exits or
// a persistent I/O pool joins its workers. Allocation failure leaves it intact.
class aligned_read_buffer {
    std::unique_ptr<uint8_t, decltype(&std::free)> buffer{nullptr, &std::free};
    size_t capacity = 0;

public:
    uint8_t * ensure(size_t bytes) {
        constexpr size_t alignment = 4096;
        if (bytes > std::numeric_limits<size_t>::max() - (alignment - 1)) {
            throw std::length_error("aligned MoE read buffer size overflow");
        }
        const size_t need = (bytes + alignment - 1) & ~(alignment - 1);
        if (capacity < need) {
            // posix_memalign also supports Android API 24; aligned_alloc does not.
            void * next = nullptr;
            if (posix_memalign(&next, alignment, need) != 0 || next == nullptr) {
                throw std::runtime_error("failed to allocate aligned MoE read buffer");
            }
            buffer.reset(static_cast<uint8_t *>(next));
            capacity = need;
        }
        return buffer.get();
    }
};

} // namespace llama_moe
