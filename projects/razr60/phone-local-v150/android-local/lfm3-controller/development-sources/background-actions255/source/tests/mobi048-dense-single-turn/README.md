# Fixed dense Qwen3.5 single-turn contract

This runner compiles the original 29-check Java contract against a complete application JAR. It does not replace production classes, start Android, load JNI, or operate a phone.

Run `python3 run_host.py --compiled-app APP_JAR --java-home JDK17 --android-jar API36_JAR --evidence EXTERNAL_EVIDENCE --out NEW_DIRECTORY`.

The external evidence directory must contain the independently collected original `chat-template.txt`, `system.txt`, `user.txt`, and independently Jinja-rendered `formatted-prompt.txt`. These files are not distributed here. Do not generate the expected render from the production constant: that would make the comparison circular. The production class pins the exact model/template/system/user hashes and the fixed 195-byte rendered input.

The contract verifies that each changed or missing input fails and that the independently rendered input is reproduced exactly. It does not establish JNI completion, hardware offload, general prompt rendering, tool dispatch, or multi-turn dialogue. The existing native termination ambiguity remains unchanged.
