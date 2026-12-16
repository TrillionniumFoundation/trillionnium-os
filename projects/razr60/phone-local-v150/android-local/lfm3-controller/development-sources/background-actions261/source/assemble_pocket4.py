#!/usr/bin/env python3
"""Legacy signing assembler excluded from the public final218 source package.

The original historical helper contains a literal signer credential argument.
It does not participate in production Java or native compilation. Use the
unsigned-only ../rebuild.py entrypoint. The exclusion and original whole-file
identity are recorded in SOURCE-REDACTION.json; credential values are absent.
"""
if __name__ == "__main__":
    raise SystemExit("Use the package root rebuild.py for unsigned HOST builds.")
