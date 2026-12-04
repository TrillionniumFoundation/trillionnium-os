#include "llama-moe-aligned-buffer.h"

#include <array>
#include <atomic>
#include <cassert>
#include <cerrno>
#include <cstdio>
#include <thread>
#include <vector>

// GNU ld wrappers count only allocations originating from posix_memalign.
// Other runtime allocations/frees do not affect the ownership assertions.
static std::array<std::atomic<void *>, 1024> live{};
static std::atomic<unsigned> allocations{0}, releases{0};
static thread_local bool fail_next_allocation = false;
extern "C" int __real_posix_memalign(void **, size_t, size_t);
extern "C" void __real_free(void *);
extern "C" int __wrap_posix_memalign(void ** out, size_t alignment, size_t size) {
    if (fail_next_allocation) {
        fail_next_allocation = false;
        return ENOMEM;
    }
    const int status = __real_posix_memalign(out, alignment, size);
    if (status == 0) {
        bool recorded = false;
        for (auto & slot : live) {
            void * empty = nullptr;
            if (slot.compare_exchange_strong(empty, *out)) { recorded = true; break; }
        }
        assert(recorded);
        ++allocations;
    }
    return status;
}
extern "C" void __wrap_free(void * pointer) {
    if (pointer) {
        for (auto & slot : live) {
            void * expected = pointer;
            if (slot.compare_exchange_strong(expected, nullptr)) { ++releases; break; }
        }
    }
    __real_free(pointer);
}

static void read_wave(unsigned repetitions) {
    static thread_local llama_moe::aligned_read_buffer buffer;
    uint8_t * first = buffer.ensure(4097);
    assert(reinterpret_cast<uintptr_t>(first) % 4096 == 0);
    first[0] = 0x5a;
    assert(buffer.ensure(5000) == first);
    fail_next_allocation = true;
    bool failed = false;
    try { buffer.ensure(16384); } catch (const std::runtime_error &) { failed = true; }
    assert(failed && buffer.ensure(5000) == first && first[0] == 0x5a);
    failed = false;
    try { buffer.ensure(std::numeric_limits<size_t>::max()); }
    catch (const std::length_error &) { failed = true; }
    assert(failed && buffer.ensure(5000) == first && first[0] == 0x5a);
    uint8_t * expanded = buffer.ensure(16384);
    assert(reinterpret_cast<uintptr_t>(expanded) % 4096 == 0);
    for (unsigned i = 0; i < repetitions; ++i) {
        assert(buffer.ensure(16000) == expanded);
        expanded[15999] = static_cast<uint8_t>(i);
    }
}

int main() {
    for (unsigned wave = 0; wave < 16; ++wave) {
        std::vector<std::thread> readers;
        for (unsigned i = 0; i < 8; ++i) readers.emplace_back(read_wave, 1);
        for (auto & reader : readers) reader.join();
        // Temporary readers and partial-pool-construction rollback both end
        // threads here. Their final allocation must already have been freed.
        assert(allocations == releases);
    }
    std::vector<std::thread> pool;
    for (unsigned i = 0; i < 8; ++i) pool.emplace_back(read_wave, 10000);
    for (auto & reader : pool) reader.join();
    assert(allocations == 272 && releases == 272);
    for (auto & slot : live) assert(slot.load() == nullptr);
    std::printf("aligned-read-buffer: allocations=%u frees=%u live=0; 136 thread exits, reuse, failure and overflow passed\n",
                allocations.load(), releases.load());
}
