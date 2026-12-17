# Xiaomi installment detail price replay

This is an offline regression for NativeXiaomiProductPage. It never invokes
ADB, the model, Android input, live observation, or an order/cart operation.

## Original evidence

Supply the unchanged task export for task
1c28996c0a9446baa5cd23f29f6de945. Two complete real detail observations,
5ef66036f41a4cd5820d94d563c4c35d (page 0009) and
20e664dc5a3a475483462ee2e44b9c68 (page 0020), contain 101 raw nodes and 61
retained references. Each original PNG and full census receipt is pinned in the
test. The production receipt factory must reconstruct every original receipt
byte. The retained Nodes are independently reconstructed from the original
published phone record, then checked against the full census by the unchanged
production projection checks. Frame identity and original window ownership
must also match the archived full Frame evidence.

Both pages display two complete accessibility descriptions:
159元划线价199元. The rich child ￥1590￥199 is not parsed as an amount.
最高享3期免息，低至49.67元/期 is preserved only as an installment condition
inside its complete 活动 / 分期免息 activity group. No installment total,
checkout price, SKU, inventory, or delivery fact is inferred.

The baseline reproduces the recorded
mirrored_price_and_direct_title_membership_required rejection. The candidate
reads the displayed 159 CNY and explicit comparison 199 CNY. The reader offers
no click, edit, finance, cart, or purchase controls and grants no task completion
authority. Actual successful business completion requires a new ordinary phone
task; this replay does not claim it.

## Scope of the production change

The additional branch accepts the real installment layout. The core price
subtree, direct title membership, exact dual descriptions, passive/interactive
roles, complete source projection, and absence of competing monetary/product
facts remain mandatory. Unrelated whole-root and whole-scroll child counts do
not define the price. Existing subsidy layouts remain on their existing paths.

Negative cases are explicitly synthetic mutations of copied values. They
cover missing source/PNG evidence, binding changes, a hidden competing amount,
third price description, other model, invalid geometry/parent membership,
ambiguous financing facts, misplaced installment conditions, incomplete census,
and attempted transaction marker changes. A separately labeled synthetic empty
raw sibling demonstrates that irrelevant raw child count alone is not a
product-price condition. Synthetic cases are never presented as observed pages.

## Invocation

    python3 -B tests/xiaomi-installment-detail/run_host.py \
      --source /absolute/source \
      --fixture /absolute/unchanged/control-task \
      --baseline /absolute/153/compiled-app.jar \
      --out /absolute/new-qualification-directory

--compiled-app may reuse an already fully compiled candidate jar. Otherwise
the runner compiles all production Java sources with the project's existing
Android/OCR dependency pins. The host test does not shadow production classes.
The runner hashes every file in the supplied task before and after execution
and writes separate baseline/candidate results and a source/fixture manifest.
