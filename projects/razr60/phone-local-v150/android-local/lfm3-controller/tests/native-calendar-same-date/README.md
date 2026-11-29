# Same-date calendar return routing

## Problem

The dedicated calendar-image branch intercepted every supported CALENDAR frame.
That included a date already shown on the original complete flight FORM and
bound to the year of the calendar opened by the model's actual date-control
action. The ordinary Session already had a model-issued Back → action receipt →
fresh FORM recheck path, but the controller never reached it in image-tools mode.

The observed prior date is a proposal for this round trip. It is not a selected
date, a verified year round trip, a flight query or a business result.

## Production change

Only two production files change, based on commit
`53dec89d937022fd69daccdba6186807a47fd2d4`.

- `NativeAppSession.calendarReturnForRequestedDate` is a read-only routing query.
  It requires the original live authorization and Selection, the current
  CALENDAR domain with its existing Back purpose, the exact original
  inspection-after evidence, and equality of the original observed proposed
  date with the full immutable requested date. It refuses an in-flight or
  pending action, stale recovery, a spent calendar Offer, selection/year proof,
  query history and date-attempt history.
- `LocalTaskController.nativeCalendarRoundRequested` excludes only that case
  from the dedicated visual-selection branch.

No action is dispatched by this helper. The ordinary phone model must still
choose the existing Back action. The original action consumer must accept its
actual receipt, and a new complete FORM must still match the proposed date
before the existing year-round-trip proof and query control become available.
The query and flight-result verification code is unchanged. A changed date on
return does not obtain a query grant. Different requested dates keep the
dedicated image-selection path.

The separate 083 visual day-transcription and final-input timing changes are
not included in this patch.

## Focused verification

Run `run_host.py` with explicit `--source`, fresh `--output`,
`--java-home` and the existing pinned `--json-jar`.

The runner verifies both full production inputs and the complete two-source
inverse/forward recorded in `SOURCE-DELTA.json`. It compiles the entire actual
Session with the shared existing pure-consumer closure. It also executes the
byte-exact controller predicate extracted from each full controller input,
inside an explicitly limited host wrapper.

The predecessor is restored byte-for-byte. Its 3 cases / 16 assertions
reproduce the forced special round for equal dates (including the complete
actual November 30 owner) and preserve the different-date route. The candidate
passes 16 cases / 97 assertions. These cover:

- Same-date routing without mutating the domain or creating proof.
- Original model Back, original receipt and fresh matching FORM consumption.
- Different day and different year preserving the special visual round.
- Missing inspection, foreign/new observation and foreign task/owner/lease.
- Unsettled, missing, rejected or wrongly timed Back outcomes.
- Changed FORM date, a spent/closed Offer and retired authorization/session.
- Original image, tools, dispatch, background and web-exclusion conditions.
- Refusal of premature model `done success`.

Source inputs and compiler tools are checked before and after each complete
run. The original earlier fixture classes are consumed as explicit host ports;
no private calendar producer or permission object is manufactured.

## Limits

This gate executes a complete production Session and the exact production
routing method. It does not execute the full Android Controller, Android
observation producer, Service, broker, model, GPU/NPU or any phone input.
Observations, installation checks, clocks and action receipts are synthetic
host boundaries. It does not demonstrate visual accuracy, a selected phone
date, a completed flight search, a fare result or all-app success. The integrated
phone build still needs a new ordinary model-driven task and its existing
full business and cleanup consumers.
