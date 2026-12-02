"""Explicit source migration from the preserved v0.10 worker to v0.12 ABI."""
SDK_COMMIT = "cbc93b313d6524b056d67975b8cc9f1f9977727b"
LLAMA_COMMIT = "93cf736a8d1d46aa922e27eb64aa712bcd5ebc30"


def adapt(source):
    def once(old, new):
        nonlocal source
        if source.count(old) != 1:
            raise RuntimeError("GenieX ABI migration source drift: " + repr(old))
        source = source.replace(old, new)
    once('#define SDK_PIN "071f609995470bdb0e0769ab964754adfaab7e47"', '#define SDK_PIN "' + SDK_COMMIT + '"')
    once('strcmp(version,"v0.10.0")&&strcmp(version,"0.10.0")',
         'strcmp(version,"v0.12.0")&&strcmp(version,"0.12.0")')
    once(',\\"prompt_tokens\\":%" PRId64', ',\\"total_prompt_tokens\\":%" PRId64 ",\\"prompt_tokens\\":%" PRId64')
    once("profile->decode_time,profile->prompt_tokens,", "profile->decode_time,profile->total_prompt_tokens,profile->prompt_tokens,")
    return source.replace("vendored GenieX v0.10.0 C ABI", "vendored GenieX v0.12.0 C ABI")
