# Readonly login guard: original HOST replay sources

These two Java sources are byte-identical to the actual 633-r2 qualification inputs. `SOURCE-PROVENANCE.json` records their full hashes and the required private fixture hashes. They exercise the production readonly login guard and original policy/intent parsers; no Android action is dispatched.

The actual new-JAR run passed 28 cases / 85 checks. The separate original 632 baseline reproduced the wrong phone-field allowance in 3 cases / 14 checks. That baseline is not counted as a new-version success. Both original result identities appear in `../../FULL-JAR-QUALIFICATION633.json`.

The source/fresh/post AX, owner, accepted-type and Xiaomi observation files are private and are not distributed. Reexecution requires authorized exact copies of all inputs in `private_raw_fixtures_required`. Do not invent replacements and call them the original evidence. Input paths grant no phone or task authority.

Using those exact inputs and locked dependencies, compile only these tests into an empty external directory with `--release 8 -proc:none -implicit:none` and an empty `-sourcepath`. `ReadOnlyLoginBaselineHost` takes `evidenceDirectory original632Jar output`; `ReadOnlyLoginGuardHost` takes `evidenceDirectory final633Jar final633Jar integrated output`. Both candidate-JAR arguments must be the same complete final JAR. A replay wrapper must pin every fixture, source, dependency and JAR before and after execution. The public integration has not rerun these restricted suites.
