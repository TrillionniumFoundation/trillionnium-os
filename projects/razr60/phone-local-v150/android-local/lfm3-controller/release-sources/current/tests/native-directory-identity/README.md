# Portable production directory identity regression

Run the public fixture with a fresh output directory:

```sh
python3 -I -B tests/native-directory-identity/RUN_PUBLIC.py --out /absolute/new-directory-test-output
```

The checked run passed 24 cases and 66 checks using the public release 618 production `private-io.inc` and generation bridge. The C source is the retained 7,496-byte fixture; the runner pins the production source set and records compiler, executable, stdout and stderr hashes. No Java or native production overlay is used.

The three positive interleavings schedule real `mkdir`, same-value `chmod`, or file creation between the held-directory and named-directory snapshots through a link-time `fstat` hook. Directory identity remains bound to device, inode, complete mode, owner UID and GID. File validation still checks its full original metadata and content conditions.

Negative cases retain directory replacement, insecure or changed mode, symlinks, removed directories, noncanonical paths and regular-file identity/content/link changes. UID mismatch uses an authored `getuid` port; six comparator controls use authored stat fields. Those controls are identified as synthetic rather than claimed as observations on an Android device.

The original Android stderr did not identify the particular directory or stat field that changed. This regression demonstrates the reviewed helper behavior under controlled interleavings; it does not establish a new phone business success or a model performance result. The previous baseline is not executed again.

[Machine-readable result](RESULT.json)
