"""Explicit source migration from the preserved v0.10 worker to v0.12 ABI."""
SDK_COMMIT = "04825a3613e3e7277bcc7e18036bf63621df0ef1"
LLAMA_COMMIT = "ee4671584cbb7da8a281e7ee846c61083fb63f58"


def adapt(source):
    def once(old, new):
        nonlocal source
        if source.count(old) != 1:
            raise RuntimeError("GenieX ABI migration source drift: " + repr(old))
        source = source.replace(old, new)
    once('#define SDK_PIN "071f609995470bdb0e0769ab964754adfaab7e47"', '#define SDK_PIN "' + SDK_COMMIT + '"')
    once('strcmp(version,"v0.10.0")&&strcmp(version,"0.10.0")',
         'strcmp(version,"v0.12.1")&&strcmp(version,"0.12.1")')
    once(',\\"prompt_tokens\\":%" PRId64', ',\\"total_prompt_tokens\\":%" PRId64 ",\\"prompt_tokens\\":%" PRId64')
    once("profile->decode_time,profile->prompt_tokens,", "profile->decode_time,profile->total_prompt_tokens,profile->prompt_tokens,")
    return source.replace("vendored GenieX v0.10.0 C ABI", "vendored GenieX v0.12.1 C ABI")
