# Xiaomi trade-in detail replay for the service offer

## Problem and scope

The original ordinary task `8cbc17330517419fb755a62462ce7d27` on installed build155 used five model-selected actions: dismiss the isolated image modal, open search, enter AX3000T, submit the product query, and open the exact AX3000T card. All five original action receipts are accepted and dispatched. Four navigation transitions were verified; the fifth reached a complete product-detail observation whose reader returned `complete_observed_trade_in_detail_membership_required`. Fourteen complete detail observations were published within the existing 45-second interval. The historical task remains failed and its cleanup is known.

The actual detail has 106 full census nodes, 60 retained nodes, and ten root children. Its equal parent/child descriptions say 159元划线价199元. The nearby offer is 点击领换新补贴, and its intervening condition says 换新补贴可享上门服务！ | 至高享3期免息. The prior reader required a different observed government-subsidy layout with 109 nodes, twelve root children, a different subsidy label/header and a government-subsidy footer. Three service-marketing rows are now visibly clipped at the scroll edge instead of fully hidden.

## Production change

Only `NativeXiaomiProductPage.java` changes. Trade-in selection uses the observed 已选 tree role; whole-page raw/retained/root/scroll child totals no longer define the product. Both documented offer variants must still have their exact mutually consistent price-adjacent offer and condition line. The price/title relationship, five-node price subtree, equal full price descriptions, exact product title, source-bound retained projection, and complete raw child membership remain checked.

The footer is located through the existing visible control/text roles, preserving its parent, geometry, uniqueness, and separate-cart/buy checks. For the service-offer variant alone, the three observed marketing rows may be original retained rows clipped exactly at the scroll viewport edge. Every other hidden role keeps the existing checks, including the complete installment group and the offscreen selected-entry group.

The full raw graph is still scanned for other products, monetary descriptions, third price descriptions and unsupported monetary text. The merged ￥1590￥199 renderer supplies no amount. The hidden 49.67-per-period text supplies no item price or inferred total. No selected SKU, quantity, address, inventory or checkout total is verified. The quote still offers no click, edit, financing, subsidy, exchange, cart, purchase or payment capability. No deadlines, replay behavior, lifecycle or phone code outside this reader change.

## Exact ordinary task originals

Supply the external immutable directory:

`/home/qq/hepta-razr-20261207-6a4173/task155-originals/8cbc17330517419fb755a62462ce7d27-r1/exact-task-originals/files/control-tasks/8cbc17330517419fb755a62462ce7d27`

The Java replay uses the first and last published detail frames (pages0006 and0019), with fixed PNG/census SHA256 values. It rehydrates the original owner and profile proof, checks PNG length/hash and companion references, reconstructs the production receipt byte for byte, and requires the entire reconstructed Frame evidence to equal the original record. Actual retained values come independently from the published phone record; they are not synthesized from the full census. Private fixture files are not copied into git.

The baseline must reproduce the actual155 rejection. The candidate must read the original price and preserve every no-action/no-purchase claim. Clearly named synthetic negative cases alter copies only, testing conflicting price/model data, offer mismatch, hidden installment membership, visible clipping/parent geometry, changed identity/window/capture, retained-versus-sealed mismatch, missing/truncated sources and dangerous footer replacement. A synthetic harmless extra raw sibling tests that a whole-page count is not the business predicate. These copies are never described as device observations.

## Run against an integrated final jar

```sh
python3 -B SOURCE/tests/xiaomi-trade-in-detail/run_host.py \
  --source SOURCE \
  --fixture ORIGINAL_TASK_DIRECTORY \
  --baseline /home/qq/hepta-razr-20261207-6a4173/integration155/build155-r1/compiled-app.jar \
  --compiled-app FINAL_COMPILED_APP_JAR \
  --out NEW_EMPTY_OUTPUT_DIRECTORY
```

Omit `--compiled-app` to compile all production Java from SOURCE first. The runner uses the already pinned JDK17, API36 headers, JSON library and OCR dependencies under the existing host toolchains. It invokes no ADB, model process, UI or application. No production class is shadowed by a test class. All original task files are hashed before and after.

The first complete qualification compiled 300 production files and passed baseline6 cases/48 assertions and candidate31 cases/192 assertions, preserving all175 original files. This is host reader qualification; the original failed phone task is unchanged and a fresh ordinary phone task is required for business completion.

## SKU prerequisite

The original 已选 marker at0/0/19 and entry at0/0/20 remain offscreen (top3121 versus viewport bottom2829), with no retained visible selector. This patch does not qualify an SKU or order-confirmation page. It preserves the existing source-bound hidden-layout descriptor so a separately authorized preview task can use the existing fresh, model-selected disclosure/navigation path. A future SKU/confirmation reader still requires actual captured pages.
