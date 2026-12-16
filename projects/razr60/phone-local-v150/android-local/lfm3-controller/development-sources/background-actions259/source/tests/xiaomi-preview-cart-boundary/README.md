# Preserve the existing cart during Xiaomi preview navigation

This production regression closes a value-admission gap before a SKU/confirmation reader is enabled. The existing protocol already forbids order submission and payment controls. It now also refuses cart navigation/mutation controls in its Target, NavigationRoute and shared action-comparator label predicate.

The tests parse two original, persisted, complete native AX pairs from a real historical failed preview task. They use the observed 购物车 / 加入购物车 labels, paths and reference digests. The baseline accepts those value objects; the candidate refuses them. No node, action, observation, task result or original receipt is rewritten. The historical task remains failed and is explicitly a negative fixture, not a successful SKU or checkout example.

Run the supplied host runner with a complete production integration151 app JAR, JDK17, Android API36 and org.json JARs, and the externally supplied original task directory. The runner compiles the actual changed production class over the complete app and checks that test classes never shadow production. It records all input digests and verifies that originals remain unchanged.

    python3 run_host.py \
      --base-app /path/to/integration151/compiled-app.jar \
      --task-dir /path/to/original/b7a13bd0d84d444aa5be3ce2a24ea673 \
      --jdk /path/to/jdk17 \
      --android-jar /path/to/android-36/android.jar \
      --json-jar /path/to/json-20240303.jar \
      --out /path/to/new/output

The fixtures contain two native-app-frame files and their original native-ax receipts for observations cdc20dede9994575b6bc1c08b0e1a193 and 2e3db1c680414462969c28e5cd226f90, plus the original owner.json and result.json. Private phone evidence is not distributed with these tests.

Additional labelled host negatives cover normalized cart/submit/payment words, while bounded variant/quantity value support stays unchanged. Accepting a value object for a label such as 立即购买 does not qualify its page or route. The production Session still has no qualified SKU/confirmation page reader and returns partial/failure after selector capture.

This qualification performs no phone input, model inference, Android lifecycle or business completion. A future semantic reader requires real SKU/confirmation originals and separate device validation.
