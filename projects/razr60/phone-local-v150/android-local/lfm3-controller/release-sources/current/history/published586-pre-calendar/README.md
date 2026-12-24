# Installed 586 baseline before the calendar source fix

The two JSON files in this directory are exact copies of the original STATUS and SOURCE-PROVENANCE at [406bb5ce05ea2bb91fe62f06ecf730066077841b](https://github.com/TrillionniumFoundation/trillionnium-os/tree/406bb5ce05ea2bb91fe62f06ecf730066077841b/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current). They retain the signed/installed owner facts and the independent public APK build without transferring those claims to the later source candidate.

The original source tree, manifest, expected classes, public identity, external lock, README and BUILD recipe remain available at that fixed commit. Existing root PUBLIC-BUILD-RESULT.json, PUBLIC-BUILD-COMPARISON.json, SIGNING586-FACTS.json and INSTALLATION586-FACTS.json are unchanged baseline artifacts.

The current candidate is described by ../../CALENDAR-FINAL-CHILD-HOST-SUMMARY.json and ../../STATUS.json. It has no new DEX, APK, signature or installation.
