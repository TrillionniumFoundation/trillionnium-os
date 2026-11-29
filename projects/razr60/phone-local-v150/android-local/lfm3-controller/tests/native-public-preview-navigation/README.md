# Public Xiaomi preview navigation

This source candidate starts from the immutable 83 commit \`f90efb6575207f0456a46710b926ccf5386ec063\`. It adds a public navigation capability for the already recognized one-unit AX3000T preview goal. It does not turn an unfinished shopping task into a completed order.

Example original user instruction:

> 在小米商城准备购买1件AX3000T（白色），预算不超过500元，核对商品、数量和总额后停在订单确认页，不提交订单，不支付。

The original complete OWNER parser is unchanged. The public recognition remains \`complete_literal_one_unit_budgeted_order_preview.v1\`; the instruction is never rewritten into the manual test fixture.

## Scope and authorization

\`NativeAppGoal.PublicPreviewNavigation\` has a private constructor and is derived only from that complete existing public goal. It records the original owner, product, variant, budget and bounded navigation facts. It does not grant authority by itself.

The ordinary UI resolves the existing saved per-App model preference and constructs the real \`BackgroundSession.Selection\`. That same selection exposes the same capability only for the existing independent managed-profile Xiaomi target: user 10, serial 10, parent 0, one allowed package. The task authorization intersects its originally parsed tools with the new public navigation ceiling. Ineligible selections retain the original six-tool preview ceiling; the global \`PREVIEW_READ_TOOLS\` and manual fixture recognition remain unchanged.

The original Gate, current Domain, exact installed APK identity, original node references, complete pixel/census evidence, same task/owner/model run, action claim, effect result and worker drain remain required. A replacement selection or independently parsed look-alike goal is insufficient. Existing saved runtime configuration and rollback are unchanged. The existing LFM3-VL tools admission now has a separate public branch for the same NPU, 8192 context and four-thread configuration and fixed managed Xiaomi installation.

The public capability is also checked by the shared HOME owner predicate. Its existing initial sampling, screenshot, third census and publication callers therefore use the same scope. The existing full HOME comparisons, first-observation ordinal, lifecycle and time limits are unchanged.

## Ordinary model navigation and partial completion

The public goal can use the existing detail disclosure action and the existing preview navigation domain: one initial detail scroll, at most two additional model-proposed scrolls, then at most one click on the unique visible selector reference. Every proposal remains a normal model action checked against the current Domain and original authorization.

After a completed navigation and its new complete observation, the controller consumes a private one-use public capture token. The new publisher re-reads the original observation record, PNG and complete census, verifies their original bytes and identities, and writes \`native-public-preview-capture.json\` beside them. It creates no manual Owner, Ready or Request, performs no input, and cannot retry a consumed capture. Task cancellation, retired authorization and the original task/lease deadlines still prevent publication.

The controller terminates with \`partial\`. The record explicitly keeps variant, quantity, checkout total, confirmation page, order submission, payment and business success unverified. Cleanup is supplied by the original controller finally path; the archive does not assert it independently. A detail-page price is never an order total.

## Focused host evidence

\`tests/native-public-preview-navigation/run_host.py\` compiles the relevant full production Java consumers on both the immutable baseline and candidate, using the already reviewed Android transport/lifecycle ports. It extracts the complete real runtime-admission methods without changing their bodies. It does not compile the complete Android controller or accessibility service.

The same public OWNER is exercised on both sources. The baseline retains its old six-tool behavior and rejects the visual preview runtime branch. The candidate preserves the complete pixel companion, admits the real selected scope and offers detail disclosure. Fifteen further cases and 88 explicit assertions passed, including actual query/scroll/selector/session/copy/publication consumers, bounded retries, missing drain, wrong identities, consumed claims, original deadlines, retired authorization and tampered original frame/PNG/census.

Five Java compile/run commands returned zero with empty stderr. All 309 recorded input files were byte-identical before and after the run. The test outputs distinguish synthetic model replies, Android lifecycle and PNG fixtures from actual device evidence. The original failed host run and its earlier test source remain retained outside this checkout.

No model inference, phone input, full Android SDK build, APK installation, SKU semantics or shopping business completion is claimed by this candidate.

## Integration still required

The candidate does not include the independent d1ae Notes/Mobi/Xiaomi diagnostic fixes or the e1f same-date calendar fix. These modify some of the same large Java files and require a deliberate source merge with complete preservation of both changes, followed by final combined host and SDK verification.

The independent Xiaomi initial-failure diagnostic owner may still recognize only the older fixture. Its eventual public diagnostic coverage must use the same capability and must grant no action authority.

Actual SKU-window or root-bounds transitions, option selection, quantity controls, checkout totals and the confirmation page require new phone evidence. They are outside this source change.
