# Current public build

Use [release-sources/current/BUILD.md](release-sources/current/BUILD.md).
The current entry point is
`release-sources/current/build/build_public.py`.

The old root `build_mac.py`, versioned 224–226 builders and archived development
snapshots do not build the current release. Their historical contents can be
read at the pre-consolidation commit; they must not be silently selected by CI.

The public builder stops at an unsigned diagnostic APK and requires explicitly
pinned authorized external inputs. The owner key, model weights, private device
records and private task fixtures are not in the public repository.
