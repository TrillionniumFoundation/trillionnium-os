# Current 632: autonomous actions, confirmation and shopping scope

## Completion from one instruction

The phone runs its own observation, local-model and tool loop after one ordinary Start. A HOST script may review Start and collect evidence; that does not mean it supplies each business action. In the audited 632 Notally task, one local `write_note` proposal produced five automatic children: create editor, enter the original title/body, leave, and reopen the unique title. All five receipts required no human confirmation, and independent fresh AX verified the literal result. [Actual peer task](PHONE-NOTALLY632-QWEN-PEER-FACTS.json)

The typed search routes likewise ground owner parameters, keep the original task/model/owner/deadline, then use fresh owned observations for each admitted child. Actual 632 Xiaomi accepted three children without Root choosing business inputs, but the App returned a data-error page. Actual 632 Ctrip did not complete its second calendar read. These demonstrate real automatic progress and real limitations, not successful price or flight retrieval. [Product](PHONE-PRODUCT632-QWEN-PEER-FACTS.json) · [Flight](PHONE-FLIGHT632-QWEN-PEER-FACTS.json)

## Which actions stop for a person

| Action class | Current behavior |
| --- | --- |
| Known nonfinancial navigation, search, scrolling, back or cancel | May continue automatically when the original policy and complete owned fresh-observation checks pass |
| Typed Note children under the captured literal owner instruction | May execute the fixed, individually grounded sequence; model output is not itself authority |
| Unknown or consequential click | Requires the exact ordinary specific-operation confirmation |
| Password, OTP or bank-ID text input | Rejected by the sensitive-input policy |
| Expired, denied or stale confirmation | Stops; no automatic approval, Start replay or deadline extension |

Confirmation is displayed in the same owned task UI: “确认本次具体操作”, with “确认执行一次” and “拒绝并停止”. The original 90-second confirmation period applies. A human choosing one of those buttons is part of the interaction and is not counted as model autonomy. JD629's verification-code confirmation expired naturally; neither button was pressed and no SMS-send action occurred. [Original JD result](PHONE-JD629-QWEN-FACTS.json)

Primary production code: [GeneralAppActionPolicy](source/src/org/trillionnium/hepta/local/GeneralAppActionPolicy.java), [confirmation](source/src/org/trillionnium/hepta/local/GeneralAppConfirmation.java), [confirmation context](source/src/org/trillionnium/hepta/local/GeneralAppConfirmationContext.java), [Main UI](source/src/org/trillionnium/hepta/local/MainActivity.java) and [Session](source/src/org/trillionnium/hepta/local/GeneralAppSession.java). Source bytes are fixed by [PUBLIC-SOURCE-MANIFEST.json](PUBLIC-SOURCE-MANIFEST.json).

## Shopping is broader than read-only search, but not a verified payment system

The code contains separate search/result, detail, preview and constrained order-submission paths. `ProductRequest` binds a literal read-only query; success requires fresh real result cards or an explicitly empty result. Displayed prices, detail, selected SKU, stock, checkout price and order/payment are separate proof fields. An accepted search click or a model's `done` is not a price or order proof. [ProductRequest](source/src/org/trillionnium/hepta/local/ProductRequest.java) · [ProductSearchWorkflow](source/src/org/trillionnium/hepta/local/ProductSearchWorkflow.java)

The transaction path binds the merchant/product/SKU/specification/quantity/CNY amount and total cap. It requires a fresh exact checkout preview, one specific ordinary approval, a durable one-shot claim and a single submission. The result reader requires a new order ID plus repeated fresh unpaid-order observations. Missing-address states, unsupported pages, unresolved checkboxes and payment/credit/autopay branches are rejected. [ShoppingTransaction](source/src/org/trillionnium/hepta/local/GeneralAppShoppingTransaction.java) · [ShoppingConfirmationPreview](source/src/org/trillionnium/hepta/local/GeneralAppShoppingConfirmationPreview.java)

**The requested address is not a structured field of that owner contract.** A page with an existing address is not proof that the system bound the user's requested address. There is also no current successful purchase/payment receipt in this publication. Generic confirmed click/type capability must not be presented as a verified, autonomous “buy this item at this price and deliver to this address” implementation. No purchase was executed for this review.

## Current model and account boundaries

632's typed flight/product/Moto routes retain their eligible Qwen NPU / 8192 / 4 gates. LFM3 has separate proven Calculator/Notally paths; the reviewed LFM3 flight/product extension belongs to the uninstalled 634 successor. The work-profile10 target is a separate user/UID/app data instance from personal-profile0. A personal-space login does not establish work-profile login or payment authorization.

The finite actual business matrix is in [APP-COVERAGE.md](APP-COVERAGE.md). HOME acceptance is a different task and cannot stand in for flight, product, note, order or payment completion.
