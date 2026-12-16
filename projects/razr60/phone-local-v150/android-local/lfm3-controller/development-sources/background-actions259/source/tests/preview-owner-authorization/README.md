# Ordinary Xiaomi preview owner authorization

The real 156 preview controller on display 169 showed the exact owner below,
a visible `task_authorization: 工具列表包含未知项目` error, and a disabled
Start button. The captured state has zero UI inputs, no Start attempt and no
business task.

```text
在小米商城准备购买1台小米路由器AX3000T（白色），预算不超过200元，核对商品、数量和总额后停在订单确认页，不提交订单、不支付。
```

## Cause and production change

The ordinary native preview grammar already accepts the Chinese list separator
in its final no-transaction clause. The generic owner tool parser first treats
`不提交订单、不支付` as one deny clause, then splits the list. It identifies
`提交`, but rejects `支付` as an unknown tool. With a comma, the existing parser
processes these two business prohibitions independently.

Only a complete owner admitted by the existing ordinary native order-preview
grammar can use the added exact `不提交[订单]、不支付/付款` interpretation.
It still denies `submit`. A versioned rule records this interpretation in the
authorization identity. `TOOLS`, `toolList`, all effect guards, model selection,
profile ownership and deadlines are unchanged. This does not add a payment,
checkout, order-submission, SKU or confirmation-page capability. Incomplete
owners, other applications/models, unknown items, appended exceptions and double
negations do not receive this branch. The manually named fixture-owner route
does not receive it.

## Qualification

The test reads the original full UI observation, captured session state, current
runtime configuration and complete saved-target JSON, with fixed SHA-256 values.
It calls the actual compiled production parser, preference decoder, resolver,
Selection constructor and authorization ceiling. The real Xiaomi preference is
still the same profile 10/user serial 10/UID 1010485 instance using LFM3-VL 2B
tools on HTP0. The final tool set remains only open/click/type/scroll/back/wait/done.

The test's Start nonce and runtime-generation values are explicitly synthetic
host binding values: no actual Start happened and no Binder, Android UI,
inference, input or SKU/order-preview success is claimed. There are no production
class substitutions or Android platform ports.

The real 156 complete jar runs first and reproduces the original error. The
candidate then admits the original owner and five grammar variants, while
sixteen unknown/incomplete/ambiguous forms remain rejected. Eight previously
valid owner contracts retain exactly the same complete evidence and
authorization identities. The existing NativeAppGoalHostTest also runs unchanged.
All four original files and all test/runtime inputs are hashed before and after.

Initial full-production qualification: 300 Java source files; baseline 22 cases /
59 assertions; candidate 27 cases / 90 assertions. Counts overlap and must not be
summed as independent coverage. The complete original state remains failed to
start; the test never rewrites it into an on-device success.

## Run against a final complete application jar

```sh
python3 -B SOURCE/tests/preview-owner-authorization/run_host.py \
  --source SOURCE \
  --compiled-app FINAL_COMPILED_APP_JAR \
  --baseline-app /home/qq/hepta-razr-20261207-6a4173/integration156/build156-r1/compiled-app.jar \
  --out FRESH_OUTPUT_DIRECTORY \
  --entry /home/qq/hepta-razr-20261207-6a4173/ordinary151-driver/sessions/xiaomi-preview156-r1/entry-1796719003708775804-capture \
  --settings /home/qq/hepta-razr-20261207-6a4173/saved-targets156-visual-r1/settings.json
```

The original UI observation SHA-256 is
`0c924b76af72da7c49f3805ad6161afd2a51895961929f3b9b2a17dc2f67e842`;
saved-target bytes SHA-256 is
`881fda60f32753be11620f7682cd0c7ba9ef2c51a7d87cc73f4b782274ce26e2`.
No private captured originals are copied into the source commit.
