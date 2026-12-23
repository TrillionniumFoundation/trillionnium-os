# Hepta current Android source

The current source capsule and unsigned HOST rebuild entry are in
[release-sources/current](release-sources/current/README.md).
That directory describes Hepta 525 with an exact source manifest, application
class inventory, explicit dependency contract, and actual public rebuild
result.

See [PUBLIC-BUILD.md](PUBLIC-BUILD.md) for the build entry point and
[COMPATIBILITY.md](release-sources/current/COMPATIBILITY.md) for repository
module boundaries. This capsule is outside the default Cargo product profile;
it does not establish a new OS or phone authority.

Public source verification and HOST rebuild equivalence are separate from
signing, installed identity, hardware execution, and phone business acceptance.
Previous source revisions remain available in Git history and are not fallback
inputs for the current release.
