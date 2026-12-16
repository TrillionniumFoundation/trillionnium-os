# Xiaomi detail navigation: actual 106-node regression

The previous classifier required 109 raw nodes, 12 root children, and 26 scroll
children. The independently archived version155 and version156 detail frames
have 106 raw nodes, 10 root children, and the same exact trade-in roles. This
classified the actual selected-item container `0/0/20` as old-layout `0/0/16`,
which is an unrelated trade-in marketing label in these pages.

The patch removes total-count coupling while preserving the bounded complete
tree, every previously required semantic role, all child slots and parents,
package/window identity, selected-entry child literals, current visibility,
reference/geometry checks, and exact whole-tree equality before a selector click.
It does not change `NativeAppSession`, first-disclosure budgets, the number of
additional scroll attempts, the task deadline, SKU readers, order routes, or input
dispatch. The first disclosure already uses the separately qualified product
detail layout; the changed predicate fixes continuation and visible-selector
classification. Actual hidden entries still have no offered click or NodeRef.

## Evidence and scope

The runner accepts two external immutable task directories, 155 task
`8cbc17330517419fb755a62462ce7d27` and156 task
`ec5782102e194f6fbdfe5bddcfaa86d3`. It hashes every original file before and after.
Four full original PNG/census/retained-Frame pairs are reconstructed using the
existing production-bound `XiaomiTradeInDetailReplay.Actual` helper. Their receipt
and PNG hashes are pinned in the test. Full receipt bytes and published Frame
evidence must agree exactly with the originals. No private page contents are
copied into this test directory or committed.

The actual phone OWNERs were quote requests and their selectors were hidden.
They are not preview-operation positives. Actual tests prove correct mapping,
unchanged quote/ownership restrictions, and absence of hidden-node clicks.
Separate **explicit host counterfactuals** bind a complete preview OWNER to the
unchanged page facts, exercise the real Session/Domain boundaries and first
disclosure offer, and compare a deliberately visible selector projection. These
are not captured screenshots, successful phone scrolls, or live input authority.
No prior query/card effect is injected into Session: missing history still denies
navigation. A motionless actual two-frame pair cannot authorize a repeat scroll.
A separately labelled hidden-bounds movement counterfactual exercises the
existing two-additional-scroll limit and current Domain; it preserves all actual
retained nodes and leaves every hidden reference unavailable. It proves host
integration of the classifier, not a phone movement or returned input effect.

The comparator counterfactual shows that current full-tree equality can pass
while `grants_dispatch` stays false. Price/target/reference/identity changes,
missing children, changed selected-item membership, expired deadlines, and cart
or submission targets remain refused. A complete unrelated marketing sibling
can vary between independently classified layouts; any change between the
before/fresh snapshots is still refused by the unchanged comparator.

## Run

Use `python3 -B tests/xiaomi-preview-detail-navigation/run_host.py` with required
`--source`, `--out` (new directory), `--fixture155`, `--fixture156`, and `--baseline`
(the frozen156 `compiled-app.jar`). Omit `--compiled-app` to compile all production
sources. Supply the final integrated jar through `--compiled-app` to repeat the
same baseline/candidate regression after integration. The runner records source,
fixture, test, and jar hashes and rejects production-class shadowing by tests.

No ADB, phone API, inference, live NodeRef, checkout action, or order/payment call
exists in this runner. SKU and order-confirmation readers remain unqualified until
actual subsequent pages are captured by a separate ordinary authorized task.
