# First rejected Xiaomi HOME pair diagnostics

This patch keeps the first complete, same-request rejected HOME graph pair across later saved-graph and sampling comparisons. Later compact summaries and counters continue. It records the exact comparator phase and original bounded exception. When both AX inputs were already constructed and match that same pair, it also records their original wrapper values and node order. The node values remain in the selected pair, so they are not duplicated.

The production decision, owner checks, publication gates, action guards and waiting deadlines are unchanged. There is no new node read, screenshot, input, retry or success assertion. Private values are emitted only after an actual failed request through the existing failed-native-census path. Successful publication clears them. The existing 2 MiB pair and 64 KiB copied-context limits remain. Extra metadata is omitted explicitly when its existing depth/list/value limits cannot represent it; in particular the unchanged copied-list limit is 256, while a full diagnostic pair retains the original 1536-node bound.

## Qualification

Run the full production Java compiler, then this runner. It can also accept --compiled-app pointing to the final complete application jar; no production class is replaced. The only platform replacement is the explicitly compiled host SystemClock port, needed to call the actual private terminal serializer. No Android lifecycle or IPC is executed.

The external fixture is the unchanged Xiaomi152 task f235887f65094f7783a461e5db6ec41c failed-native-census.json, SHA-256 61b1733fe22a1e77c018db3afbcc948459a3522035bf493c7d1667a58321f164. Its actual retained 77-node values are used to exercise the diagnostic call sequence. They are NOT claimed to be the lost first real rejected pair. That first pair was overwritten in152 and requires a fresh phone run.

The tests reproduce refusal → saved_graph → sample_graph, repeated refusals, incomplete/foreign data, terminal immutability, successful publication clearing, pair budget refusal, producer-shaped AX metadata with real Service-only statistics and Integer/Long representation differences, exact-node/window/read binding, and the existing metadata size limit. A separate explicit over-budget fault injection invokes the real private serializer and verifies that node omission also removes dependent replay metadata. Synthetic wrapper/fault values are never represented as physical observations or business success.

Example, using a final compiled application:

```sh
python3 -B tests/xiaomi-first-rejected-pair/run_host.py \
  --source /absolute/current/source \
  --out /absolute/new/qualification-directory \
  --compiled-app /absolute/final/compiled-app.jar \
  --baseline /home/qq/hepta-razr-20261207-6a4173/integration152/build152-r1/compiled-app.jar \
  --fixture /home/qq/hepta-razr-20261207-6a4173/xiaomi152-failure-r1/exact-task-originals/files/control-tasks/f235887f65094f7783a461e5db6ec41c/failed-native-census.json
```

A passing host result establishes the diagnostics behavior. It does not establish that the shopping task succeeded or resolve the original HOME comparator refusal.
