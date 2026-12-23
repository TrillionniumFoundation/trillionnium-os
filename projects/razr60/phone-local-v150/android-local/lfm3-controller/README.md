# Hepta current Android source

The current source capsule and unsigned HOST rebuild entry are in
[release-sources/current](release-sources/current/README.md).
That directory describes Hepta 531 with an exact source manifest, complete
application class inventory, and explicit dependency contract.

The actual owner build, HOST qualification, and standard signature have been
verified. The public source projection is checked; a separate public 531 rebuild
and 531 phone acceptance remain pending. See the capsule's STATUS.json and
VALIDATION.md for these distinct scopes.

See [PUBLIC-BUILD.md](PUBLIC-BUILD.md) for the build entry and
[COMPATIBILITY.md](release-sources/current/COMPATIBILITY.md) for repository
module boundaries. The capsule is outside the default Cargo product profile.
Earlier revisions remain in Git history, not as current fallback inputs.
