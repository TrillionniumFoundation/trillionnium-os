#!/usr/bin/env python3
"""Compile and exercise the controller's real host-testable code; no phone/network.

All outputs go to a new directory. Host passes establish neither Android
compilation nor model inference, acceleration, phone effects, or release status.
"""
import argparse
import hashlib
import importlib.util
import json
from pathlib import Path
import shutil
import stat
import subprocess
import sys
import time
import host_gate082
import host_gate083
import host_gate084
import host_gate085, host_gate086, host_gate087

ROOT=Path(__file__).resolve().parents[1]
PURE_CLASSES=['NativeCalendarOcrCancellation','NativeCalendarOcrEvidence','NativeCtripCityProbe','NativeCtripFormObservation', 'NativeSearchDecision', 'ObservationCaptureEvidence','PixelNativeCensusEvidence', 'NativeXiaomiSearchInputObservation', 'NativeActionSnapshotCheck', 'NativeAppEvidence', 'NativeAppDomain', 'NativeXiaomiDetailScroll', 'NativeXiaomiPreviewNavigation', 'NativeCtripFlightPage', 'NativeXiaomiProductPage', 'BackgroundTaskTarget', 'NativeAppGoal', 'NotesCreateWorkflow', 'NotesOwnerIntent', 'CalculatorTaskInputGuard', 'CalculatorGoalContract', 'CalculatorCompletionEvidence', 'NotesTaskPhaseGuard', 'TaskCompletionGate', 'NotesCompletionEvidence', 'FixedIntentAttemptGuard', 'LastModelDecisionProjection', 'BackgroundPermissionPreparation', 'TaskAuthorization', 'QualificationScope', 'ActionDecision', 'ActionPolicy', 'ObservedTargetLabels', 'ObservedAppLabels', 'ObservedScrollActions', 'ObservedImeEnter', 'SubmitAttemptGuard', 'ObservationStabilityGate', 'RecentActionProjection', 'PersistentActionPolicy', 'ImeVisibility', 'ObservationState', 'ObservedWindowMetadata', 'ObservedChildText', 'RepeatActionGuard', 'SameStateNoEffectGuard', 'DecisionGrammar', 'ModelProfile', 'NativeBudgetVerifier', 'LocalRuntimeConfig', 'ModelFileVerifier', 'ConservativeTokenBudget', 'MemoryAvailability', 'AppCatalogueRanker', 'SessionRecovery', 'MobiMindPins', 'MobiMindContract', 'MobiMindSessionContract', 'UiVenusPins', 'UiVenusInputContract', 'UiVenusRequestContract', 'UiVenusContract', 'UiVenusProcessContract', 'UiVenusSessionContract', 'DiagnosticStartupGate', 'ObservedTextProjection', 'ObservedTransitionProjection', 'CompactTaskHistory', 'PromptActionDomain', 'RecoveryQuiescence', 'RecoveryDispatch', 'RecoveryJournalTransaction', 'RecoverySlotHandoff', 'WarmProcessSession', 'OwnedWorkerCancellation', 'Mobi047Pins', 'Mobi047Contract', 'Mobi047ProcessSession']


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out",required=True,type=Path)
    parser.add_argument("--json-jar",required=True,type=Path,
                        help="Existing fixed org.json 20240303 JAR; this runner never downloads dependencies")
    args=parser.parse_args()
    out=args.out.expanduser().resolve()
    out.mkdir(parents=True,exist_ok=False)
    java=shutil.which("java"); cc=shutil.which("cc")
    if not java or not cc: raise RuntimeError("Existing JDK and C compiler required; no installation attempted")
    compiler=[shutil.which("javac")] if shutil.which("javac") else [java,"-m","jdk.compiler/com.sun.tools.javac.Main"]
    report={"schema":"hepta.host-checks.v3","scope":"host_only","all_pass":False,
            "android_compiled":False,"phone_tested":False,"native_grammar_model_tested":False,
            "external_model_used":False,"started_host_wall_ms":int(time.time()*1000),"checks":[]}
    source_dir=ROOT/"src/org/trillionnium/hepta/local"
    sources=[source_dir/(name+".java") for name in PURE_CLASSES]
    sources.append(ROOT/"tests/mobi047/Mobi047ProcessHostAssertions.java")
    sources += [source_dir/"web/WebFlightGoal.java",source_dir/"web/WebShoppingGoal.java",
                ROOT/"tests/web-flight/legacy-boundary/WebFlightDomain.java",
                ROOT/"tests/web-flight/legacy-boundary/WebShoppingQuote.java",
                ROOT/"tests/native-app/legacy-boundary/NativeAppSession.java",
                ROOT/"tests/native-app/legacy-boundary/NativeSearchPlanning.java",
                ROOT/"tests/native-app/legacy-boundary/NativeSearchSession.java"]
    report["web_fixture_boundary"]="Legacy non-Web tests use a type-only WebTaskDomain whose methods throw; actual Web classes have an independent gate"
    report["native_fixture_boundary"]="Legacy non-native tests compile the real pure NativeAppEvidence/Domain and an unconstructible all-throw NativeAppSession; native session execution has an independent mandatory gate"
    sources += [ROOT/"src/org/trillionnium/hepta/background"/(name+".java") for name in ("FixedIntentTools","FixedIntentTarget","BrokerProtocol","PublicPermissionControllerUi","PublicOwnGroupPolicy","BackgroundOwnedTaskPolicy","ProfileIdentity","ProfileTarget", 'ProfileNotesTarget',"WindowOwnership")]
    automatic_helper=ROOT/"tests/native-app/legacy-boundary/prepare_search_pure.py"
    automatic_spec=importlib.util.spec_from_file_location("old_pure_automatic_boundary",automatic_helper)
    automatic_boundary=importlib.util.module_from_spec(automatic_spec);automatic_spec.loader.exec_module(automatic_boundary)
    sources=automatic_boundary.add_auto_boundary(ROOT,sources)
    report["automatic_fixture_boundary"]={
        "helper_path":str(automatic_helper),
        "compiler_path":str(ROOT/"tests/native-app/legacy-boundary/BackgroundAutoTargetResolver.java"),
        "constructors_private_and_throwing":True,"authority_endpoints_always_refuse":True,
        "automatic_selection_executed":False,"actual_target_compiled":True}
    tests=sorted((ROOT/"tests").glob("*HostTest.java"))+[
        ROOT/"tests/action-parser/ActionDecisionHostTest.java",
        ROOT/"tests/action-grammar/DecisionGrammarHostTest.java"]
    def all_inputs():
        paths=set(ROOT.glob("*.py"))
        paths.add(ROOT/"tests/vlm-contract/requirements.txt")
        paths.add(ROOT/"native/vlm-worker/PROTOCOL.md")
        paths.add(ROOT/"tests/lfm3-vl-profile/runtime-observe.json")
        paths.add(ROOT/"tests/native-xiaomi-detail-mirror/detail-shape.json")
        paths.add(ROOT/"native/vlm-worker/tests/runtime-pins/d125-installed-runtime-metadata.json")
        paths.add(ROOT/"native/local-mobi047-runtime-pins.json")
        paths.add(ROOT/"native/local-mobi047-prefill512-runtime-pins.json")
        paths.add(ROOT/"tools/mobi047_checkpoint0_source.json")
        paths.add(ROOT/"native/calendar-ocr-runtime-pins.json")
        paths.add(ROOT/"tests/mobi047-installed-assets/actual-native-metadata.json")
        paths.add(ROOT/"tests/private-write-timing/ax-service-changes.json")
        for extra_root in ("tests/mobi047-control-pipe","tests/notes-physical-concurrency",
                           "tests/mobi047-checkpoint0","tests/source087-qualification",
                           "tests/public-profile-first-history-refusal","tests/owned-recents-projection",
                           "tests/bootstrap-profile-absence","tests/profile-recovery-census",
                           "tests/native-calendar-compact","tests/xiaomi-vl-auto",
                           "tests/native-ctrip-home-observation","tests/native-search-final-target-census",
                           "tests/ui-memory-feedback","tests/native-calendar-projection","tests/native-xiaomi-home-observation",
                           "tests/native-ctrip-form-history-evidence","tests/mobi047-bundle-import","tests/offline-model-import","tests/native-xiaomi-detail-scroll",
                           "tests/native-calendar-source-admission","tests/native-xiaomi-home-ordinary-read","tests/native-mobi-task-deadline",
                           "tests/notes-fixed-intent-fresh","tests/native-calendar-crop-candidates","tests/source082-qualification",
                           "tests/native-xiaomi-initial-census-diagnostics",
                           "tests/native-xiaomi-preview-navigation","tests/native-calendar-final-input",
                           "tests/native-xiaomi-home-initial-sampling","tests/mobi-notes-prompt",
                           "tests/source083-qualification","tests/native-xiaomi-product/fixtures",
                           "tests/source086-qualification","tests/gemma4-visual",
                           "tests/source086-observation-qualification",
                           "tests/native-ctrip-post-effect-read","tests/native-xiaomi-home-initial-seed",
                           "tests/source085-qualification","tests/natural-owner-entry",
                           "tests/native-ctrip-city-probe","tests/native-xiaomi-ordinary-preview",
                           "tests/native-xiaomi-screenshot-refusal","tests/native-calendar-local-ocr"):
            paths.update(p for p in (ROOT/extra_root).rglob("*") if p.is_file()
                         and "__pycache__" not in p.parts and p.suffix!=".pyc")
        paths.add(ROOT/"tests/mobi047-prefill-profile/upstream-qwen35moe.cpp.inc")
        paths.add(ROOT/"native/local-vlm-runtime-pins.json")
        paths.add(ROOT/"native/vlm-worker/SOURCE.json")
        paths.update((ROOT/"native/vlm-worker/provenance").glob("*.json"))
        mobi_source=ROOT/"native/runtime-candidates/mobi047"
        paths.update(mobi_source/name for name in ("HOST-VENDOR.json","runtime-dependencies.json","pins.json",
            "IPC-V1.md","provenance/ANDROID-BUILD-R3.json"))
        paths.update(p for p in mobi_source.rglob("*") if p.is_file()
            and "__pycache__" not in p.parts and p.suffix!=".pyc")
        paths.update(ROOT/"tests/local-model-settings"/name for name in ("CASE-CONTRACT.json","PRODUCTION-SOURCES.json","README.md"))
        paths.update(ROOT/"tests/local-model-settings-visual"/name for name in ("CASE-CONTRACT.json","OBSERVE-CASE-CONTRACT.json","TOOLS-CASE-CONTRACT.json","README.md"))
        paths.add(ROOT/"tests/native-search-post-d-getter/PostDGetterCases.fragment")
        paths.update(ROOT/"tests/native-search-producer"/name for name in (
            "92dc-retired-without-input.json","AfterTargetExpectedCases.json","CapturedLabelExpectedCases.json",
            "InitialClientCacheExpectedCases.json","MODAL-HANDOFF-VALIDATION.json",
            "PostBackClientCacheExpectedCases.json","dcc738-planning-censuses.json"))
        paths.add(ROOT/"tests/notes-task-info-reader/synthetic-notes-census.json")
        paths.add(ROOT/"tests/notes-token-retirement/actual-c672-taskinfo-fields.json")
        paths.add(ROOT/"tests/profile-cleanup-sampling/fixtures-synthetic/before-recents.txt")
        paths.add(ROOT/"tests/background-broker/535-close-reply.json")
        paths.add(ROOT/"tests/private-write-timing/managed-notes-service-delta.json")
        paths.add(ROOT/"tests/managed-profile-notes/production-predecessor.json")
        for directory, extensions in (("src",("*.java",)),("tests",("*.java","*.py","*.template","*.inc")),
                                      ("native",("*.c","*.cpp","*.h","*.hpp","*.inc","*.py")),("tools",("*.py",))):
            for extension in extensions: paths.update((ROOT/directory).rglob(extension))
        paths.update(p for p in (ROOT/"tests/completion/fixtures").rglob("*") if p.is_file())
        paths.update(p for p in (ROOT/"tests/text-only-click/fixtures").rglob("*") if p.is_file())
        paths.update(p for p in (ROOT/"tests/notes-task-phase/fixtures").rglob("*") if p.is_file())
        paths.update(p for p in (ROOT/"tests/calculator-completion/fixtures").rglob("*") if p.is_file())
        paths.update(p for p in (ROOT/"tests/calculator-input/fixtures").rglob("*") if p.is_file())
        paths.update(p for p in (ROOT/"tests/notes-editor-phase/fixtures").rglob("*") if p.is_file())
        paths.update(p for p in (ROOT/"tests/completion-status/fixtures").rglob("*") if p.is_file())
        paths.update(p for p in (ROOT/"tests/observation-collection/fixtures").rglob("*") if p.is_file())
        paths.update(p for p in (ROOT/"tests/notes-create-workflow/fixtures").rglob("*") if p.is_file())
        paths.update(p for p in (ROOT/"tests/profile-permission-transient/fixtures").rglob("*") if p.is_file())
        paths.add(ROOT/"tests/profile-permission-transient/README.md")
        paths.add(ROOT/"tests/native-app-provider/fixtures/ctrip-startup-promotion-native-ax.json")
        paths.add(ROOT/"tests/native-search-producer/2a5063-navigation-censuses.json")
        paths.add(ROOT/"tests/native-search-producer/1d0e0e-navigation-censuses.json")
        paths.add(ROOT/"tests/native-search-producer/0b742-execution-censuses.json")
        paths.add(ROOT/"tests/native-search-producer/dcc738-progress-censuses.json")
        paths.add(ROOT/"tests/native-search-producer/r38-planning-captures.json")
        paths.add(ROOT/"tests/native-form-history-actions/d1e685-query-refusals.json")
        paths.add(ROOT/"tests/native-form-history-actions/86b343-departure-year-refusals.json")
        paths.add(ROOT/"tests/native-search-producer/99c24-retired-search.json")
        paths.add(ROOT/"tests/native-search-producer/6bea-search-icon-censuses.json")
        paths.add(ROOT/"tests/native-search-session/8436-retained-login.json")
        paths.add(ROOT/"tests/native-search-producer/SearchIconCases.fragment")
        paths.update((ROOT/"tests/native-search-producer").glob("*.fragment"))
        paths.add(ROOT/"tests/native-ctrip-login-form-terminal/40c65-calendar-fare.json")
        paths.update((ROOT/"tests/native-calendar-sibling/fixtures").glob("*"))
        paths.add(ROOT/"tests/native-auto-target/fixtures/legacy-ctrip-gui.json")
        for fixture_root in ("tests/sdk-exception-failure-audit/fixtures",
                             "tests/owned-generation-cleanup/fixtures",
                             "tests/vlm-contract/fixtures"):
            paths.update(p for p in (ROOT/fixture_root).rglob("*") if p.is_file())
        # Exact additional members of the current Ctrip full fixture/override source inventory.
        # Keep the existing consumer strict: each is included in both outer full-SHA reads.
        paths.update(ROOT/relative for relative in (
            'tests/action-parser/README.md',
            'tests/booking-budget-integration/HOST-VALIDATION.json',
            'tests/fixtures/ui-venus-sdk010-packaging-pins.json',
            'tests/flight-carousel-count/README.md',
            'tests/flight-observation-worker/fixtures/actual-flight-r2/OLD-PREDICATE-REPLAY.summary.json',
            'tests/flight-observation-worker/fixtures/actual-flight-r2/PROVENANCE.json',
            'tests/flight-observation-worker/fixtures/actual-flight-r2/raw-47376b85b83d4797ba0a8776eb83698af269df66621c405bb644698501cf2983.json',
            'tests/flight-observation-worker/fixtures/actual-flight-r2/raw-8fef0a4b1d774fe097edc1d63709213585bee4e24b3e4aaea1a723026e3c5209.json',
            'tests/home-goal-structure-integration/HOST-VALIDATION.json',
            'tests/last-model-decision/PROVENANCE.json',
            'tests/last-model-decision/step-03-model-output.txt',
            'tests/last-model-decision/step-04-prompt.txt',
            'tests/local-model-settings-qwen/README.md',
            'tests/managed-profile-notes/README.md',
            'tests/moe-compact-grammar/fixtures/PROVENANCE.json',
            'tests/moe-compact-grammar/fixtures/case05-partial.txt',
            'tests/native-action-integration/BridgeCases.fragment',
            'tests/native-action-integration/PublicationActionCases.fragment',
            'tests/native-action-integration/XiaomiGuardCases.fragment',
            'tests/native-action-integration/fixtures/r17-xiaomi-open-search-rejection.json',
            'tests/native-action-integration/fixtures/r18-xiaomi-open-search-rejection.json',
            'tests/native-app-facts/fixtures/ctrip-869-flight-form.xml',
            'tests/native-app-provider/FIXTURES.json',
            'tests/native-app-provider/fixtures/calendar-result.xml',
            'tests/native-app-provider/fixtures/calendar14.xml',
            'tests/native-app-provider/fixtures/ctrip-cold-home-grid.json',
            'tests/native-app-provider/fixtures/ctrip-date-reservation-r18/PROVENANCE.json',
            'tests/native-app-provider/fixtures/ctrip-date-reservation-r18/step-02-after.json',
            'tests/native-app-provider/fixtures/ctrip-date-reservation-r18/step-02-before.json',
            'tests/native-app-provider/fixtures/ctrip-date-reservation-r18/step-03-after.json',
            'tests/native-app-provider/fixtures/ctrip-date-reservation-r18/step-04-after.json',
            'tests/native-app-provider/fixtures/ctrip-date-reservation-r18/step-05-action.json',
            'tests/native-app-provider/fixtures/ctrip-loading-r18.json',
            'tests/native-app-provider/fixtures/ctrip-login-r18-redacted.json',
            'tests/native-app-provider/fixtures/ctrip-sms-login-r18-provenance.json',
            'tests/native-app-provider/fixtures/ctrip-sms-login-r18.json',
            'tests/native-app-provider/fixtures/form14.xml',
            'tests/native-app-provider/fixtures/form17.xml',
            'tests/native-app-provider/fixtures/home.xml',
            'tests/native-app-provider/fixtures/overlay14.xml',
            'tests/native-app-provider/fixtures/reset14.xml',
            'tests/native-app-provider/fixtures/result14.xml',
            'tests/native-app-provider/fixtures/result16.xml',
            'tests/native-app-provider/fixtures/result17-second.xml',
            'tests/native-app-provider/fixtures/result17.xml',
            'tests/native-app-provider/fixtures/xiaomi-filled-toolbar-42fb/PROVENANCE.json',
            'tests/native-app-provider/fixtures/xiaomi-filled-toolbar-42fb/b15f855f68674e8db86c77cf02d04785-native-ax.json',
            'tests/native-app-provider/fixtures/xiaomi-filled-toolbar-42fb/fa594195d78840f69f4f620eea47fb32-native-ax.json',
            'tests/native-app-provider/fixtures/xiaomi-filled-toolbar-42fb/native-app-binding.json',
            'tests/native-app-provider/fixtures/xiaomi-filled-toolbar-42fb/step-03-action.json',
            'tests/native-app-provider/fixtures/xiaomi-filled-toolbar-42fb/step-04-after.json',
            'tests/native-app-provider/fixtures/xiaomi-filled-toolbar-42fb/step-04-before.json',
            'tests/native-app-provider/fixtures/xiaomi-frame-layout-toolbar-r8/PROVENANCE.json',
            'tests/native-app-provider/fixtures/xiaomi-frame-layout-toolbar-r8/step-03-before.json',
            'tests/native-app-provider/fixtures/xiaomi-frame-layout-toolbar-r8/step-04-before.json',
            'tests/native-app-provider/fixtures/xiaomi-frame-layout-toolbar-r8/step-05-before.json',
            'tests/native-app-provider/fixtures/xiaomi-query-stale-e7ef24/92c4b25021fe4385b28eed28d9f583a2-native-ax.json',
            'tests/native-app-provider/fixtures/xiaomi-query-stale-e7ef24/PROVENANCE.json',
            'tests/native-app-provider/fixtures/xiaomi-query-stale-e7ef24/d32cf3d7573345f68183b18233b0c8ee-native-ax.json',
            'tests/native-app-provider/fixtures/xiaomi-query-stale-e7ef24/native-app-binding.json',
            'tests/native-app-provider/fixtures/xiaomi-query-stale-e7ef24/native-app-outcome-03.json',
            'tests/native-app-provider/fixtures/xiaomi-query-stale-e7ef24/step-03-action-derived.json',
            'tests/native-app-provider/fixtures/xiaomi-query-stale-e7ef24/step-03-before.json',
            'tests/native-app-provider/fixtures/xiaomi-query-stale-e7ef24/step-04-before.json',
            'tests/native-app-provider/fixtures/xiaomi-search-hint-width-r18/PROVENANCE.json',
            'tests/native-app-provider/fixtures/xiaomi-search-hint-width-r18/step-01-action.json',
            'tests/native-app-provider/fixtures/xiaomi-search-hint-width-r18/step-02-action.json',
            'tests/native-app-provider/fixtures/xiaomi-search-hint-width-r18/step-03-action.json',
            'tests/native-app-provider/fixtures/xiaomi-search-results.xml',
            'tests/native-app-routing/fixtures/r6-ctrip-background-cleanup.json',
            'tests/native-app-routing/fixtures/r6-ctrip-background-cleanup.provenance.json',
            'tests/native-ax-canonical-reuse/README.md',
            'tests/native-ax-initial-sampling-pair/InitialSamplingPairCases.fragment',
            'tests/native-ax-observation/AxPipelineCases.fragment',
            'tests/native-ax-observation/EmptyLoadingCases.fragment',
            'tests/native-ax-sampling-pair/SamplingPairCases.fragment',
            'tests/native-ax-transient-read/AxTransientReadCases.fragment',
            'tests/native-calendar-back-ax/AxTransientReadCases.fragment',
            'tests/native-calendar-back-read/CalendarBackCases.fragment',
            'tests/native-change-diagnostic/STRUCTURE-HOST-VALIDATION.json',
            'tests/native-containment-diagnostic/README.md',
            'tests/native-ctrip-calendar/fixtures/PROVENANCE.json',
            'tests/native-ctrip-calendar/fixtures/actual-empty-background.json',
            'tests/native-ctrip-calendar/fixtures/main-calendar.xml',
            'tests/native-ctrip-calendar/fixtures/main-form17.xml',
            'tests/native-ctrip-calendar/previous-f842/NativeCtripFlightPage.java.txt',
            'tests/native-ctrip-caption/README.md',
            'tests/native-ctrip-child-identity/ChildIdentityCases.fragment',
            'tests/native-ctrip-coherent-census/CtripCoherentCases.fragment',
            'tests/native-ctrip-form-observation/README.md',
            'tests/native-ctrip-form-observation/form-region-nodes.json',
            'tests/native-ctrip-form-sampling/CtripFormSamplingCases.fragment',
            'tests/native-ctrip-onboarding/README.md',
            'tests/native-ctrip-sampling-form/README.md',
            'tests/native-ctrip-sampling-form/SamplingFormCases.fragment',
            'tests/native-ctrip-sampling-form/legacy-port-predecessor.json',
            'tests/native-ctrip-saved-graph/SavedGraphCases.fragment',
            'tests/native-form-history-observation/HistoryPipelineCases.fragment',
            'tests/native-observation-events/EventPipelineCases.fragment',
            'tests/native-observation-events/PostCaptureSettleCases.fragment',
            'tests/native-observation-events/PublicationRecheckCases.fragment',
            'tests/native-observation-events/SavedGraphSeedCases.fragment',
            'tests/native-observation-read-retry/README.md',
            'tests/native-observation-retry/README.md',
            'tests/native-observation-retry/ReadRetryPipelineCases.fragment',
            'tests/native-observation-screenshot-seed/ScreenshotGraphSeedCases.fragment',
            'tests/native-observation-snapshot/SnapshotPipelineCases.fragment',
            'tests/native-post-effect-sampling/SamplingCases.fragment',
            'tests/native-private-path/race-test.c',
            'tests/native-query-reservation/README.md',
            'tests/native-query-reservation/fixtures/synthetic-carousel.json',
            'tests/native-search-carousel-edge/RECOVERY.md',
            'tests/native-search-carousel-edge/banner-censuses.json',
            'tests/native-search-carousel-edge/derived-censuses.json',
            'tests/native-search-final-replacement-incomplete/EXPECTED-CASES.json',
            'tests/native-search-final-replacement-incomplete/FinalReplacementIncompleteCases.fragment',
            'tests/native-search-first-post-d/EXPECTED-CASES.json',
            'tests/native-search-first-post-d/FirstPostDFenceCases.fragment',
            'tests/native-search-modal/recorded-5b8-modal-censuses.json',
            'tests/native-stale-recovery/ControllerAwaitBridge.fragment',
            'tests/native-stale-recovery/README.md',
            'tests/native-stale-recovery/RecoveryCases.fragment',
            'tests/native-xiaomi-budget-preview/PRICE-DOMAIN-VALIDATION.json',
            'tests/native-xiaomi-detail-mirror/README.md',
            'tests/native-xiaomi-direct-card/PROVENANCE.json',
            'tests/native-xiaomi-direct-card/direct-card-nodes.json',
            'tests/native-xiaomi-home-loading/LoadingSessionCases.fragment',
            'tests/native-xiaomi-home-loading/README.md',
            'tests/native-xiaomi-home-loading/fixtures/PROVENANCE.json',
            'tests/native-xiaomi-home-loading/fixtures/actual-binding.json',
            'tests/native-xiaomi-home-loading/fixtures/actual-observation.json',
            'tests/native-xiaomi-home-loading/fixtures/actual-page.json',
            'tests/native-xiaomi-image-modal/fixtures/PROVENANCE.json',
            'tests/native-xiaomi-image-modal/fixtures/actual-binding.json',
            'tests/native-xiaomi-image-modal/fixtures/actual-observation.json',
            'tests/native-xiaomi-image-modal/fixtures/actual-page.json',
            'tests/native-xiaomi-location/fixtures/PROVENANCE.json',
            'tests/native-xiaomi-location/fixtures/public-location-observation.json',
            'tests/native-xiaomi-location/fixtures/public-native-app-page.json',
            'tests/native-xiaomi-location/fixtures/public-native-prompt-source.json',
            'tests/native-xiaomi-login/LoginSessionCases.fragment',
            'tests/native-xiaomi-login/LoginWindowCases.fragment',
            'tests/native-xiaomi-login/README.md',
            'tests/native-xiaomi-login/fixtures/PROVENANCE.json',
            'tests/native-xiaomi-login/fixtures/synthetic-binding.json',
            'tests/native-xiaomi-login/fixtures/synthetic-observation.json',
            'tests/native-xiaomi-login/fixtures/synthetic-page.json',
            'tests/native-xiaomi-query-stability/QueryBridgeCases.fragment',
            'tests/native-xiaomi-query-stability/README.md',
            'tests/native-xiaomi-query-stability/real-censuses.json',
            'tests/native-xiaomi-search-entry/fixtures/PROVENANCE.json',
            'tests/native-xiaomi-search-entry/fixtures/home.json.gz',
            'tests/native-xiaomi-search-entry/fixtures/loading.json.gz',
            'tests/native-xiaomi-search-entry/fixtures/login.json.gz',
            'tests/native-xiaomi-search-entry/fixtures/manual-search-entry-RESULT.json',
            'tests/native-xiaomi-search-history/CONTRACT.json',
            'tests/native-xiaomi-search-history/HistoryInputCases.fragment',
            'tests/native-xiaomi-search-history/README.md',
            'tests/native-xiaomi-search-input-bridge/InputActionCases.fragment',
            'tests/native-xiaomi-search-input-bridge/InputHistoryCases.fragment',
            'tests/native-xiaomi-search-input/real-censuses.json',
            'tests/notes-after-release-reader/README.md',
            'tests/notes-app-qualified-create/real-owner-50af.json',
            'tests/notes-cancelled-absence/README.md',
            'tests/notes-nonscroll-editor/fixtures/DESCRIPTORS.json',
            'tests/notes-nonscroll-editor/fixtures/PROVENANCE.json',
            'tests/notes-nonscroll-editor/fixtures/previous-v67-NotesCompletionEvidence.java.txt',
            'tests/notes-nonscroll-editor/fixtures/previous-v67-completionFrame.java.txt',
            'tests/notes-nonscroll-editor/fixtures/v66-scrollable.json',
            'tests/notes-nonscroll-editor/fixtures/v67-after.json',
            'tests/notes-nonscroll-editor/fixtures/v67-readiness-2.json',
            'tests/notes-nonscroll-editor/fixtures/v67-readiness-3.json',
            'tests/notes-nonscroll-editor/fixtures/v67-readiness-4.json',
            'tests/notes-owner-intent/README.md',
            'tests/notes-task-info-reader/8a2c-first-failure.json',
            'tests/notes-task-info-reader/README.md',
            'tests/notes-task-info-reader/active-root-transition.json',
            'tests/notes-token-retirement/PENDING-RETIREMENT-VALIDATION.json',
            'tests/notes-token-retirement/TASKINFO-RECOVERY-VALIDATION.json',
            'tests/notes-workflow-aborted-after-back/source-inverse.json',
            'tests/notes-workflow-close-recovery/README.md',
            'tests/notes-workflow-partial-retirement/VALIDATION.json',
            'tests/notes-workflow-retirement-refusal/EOF-SUCCESSOR-VALIDATION.json',
            'tests/observation-diagnostics/DiagnosticPipelineCases.fragment',
            'tests/observation-hints/PROVENANCE.json',
            'tests/observation-hints/step-04-before.json',
            'tests/observation-hints/step-04-prompt.txt',
            'tests/owned-generation-cleanup/fixture-main.c',
            'tests/owned-generation-mixed-uid/fixtures/PROVENANCE.json',
            'tests/owned-generation-mixed-uid/fixtures/ci-b316-empty-RESULT.json',
            'tests/owned-generation-mixed-uid/fixtures/ci-b316-helper.stderr',
            'tests/owned-generation-mixed-uid/mixed_uid_main.c',
            'tests/owned-single-task/fixtures/PROVENANCE.json',
            'tests/owned-single-task/fixtures/activities-shape.txt',
            'tests/owned-single-task/fixtures/recents-shape.txt',
            'tests/pending-capture-integration/HOST-VALIDATION.json',
            'tests/personal-notes-absence/README.md',
            'tests/profile-cleanup-recents-first/PRODUCTION-r1.patch',
            'tests/profile-cleanup-recents-first/WHOLE-INVERSE-r1.json',
            'tests/profile-cleanup-sampling/README.md',
            'tests/profile-cleanup-settle/README.md',
            'tests/profile-cleanup-settle/production-predecessor.json',
            'tests/profile-isolation-integration/HOST-VALIDATION.json',
            'tests/profile-isolation-integration/README.md',
            'tests/profile-permission-initialization/README.md',
            'tests/profile-permission-ready-confirmation/README.md',
            'tests/profile-postlaunch-recovery/README.md',
            'tests/profile-recents-uid/README.zh-CN.md',
            'tests/profile-recovery-census/EMPTY-COMMAND-VALIDATION.json',
            'tests/profile-recovery-platform/README.md',
            'tests/public-profile-absence/README.md',
            'tests/public-screen-lease/README.md',
            'tests/recovery-application/README.md',
            'tests/recovery-inventory/README.md',
            'tests/session-terminal/README.md',
            'tests/session-terminal/legacy-r13-source.json',
            'tests/shopping-observation-retry/fixtures/actual-shopping-v57-r1/PROVENANCE.json',
            'tests/shopping-observation-retry/fixtures/actual-shopping-v57-r1/raw-3b37b1d955864f03bdb24ab483e67110bc811bd3ca8b4cc08bfb0961a11322f2.json.gz',
            'tests/shopping-observation-retry/fixtures/actual-shopping-v57-r1/raw-d1f6d97e7d4e4270a6f975b3a908fa2a9ee9f9536f01417094034b13c6bcc9ff.json.gz',
            'tests/shopping-observation-retry/fixtures/actual-shopping-v57-r1/scope-observation-d257d8d2bf6543db9b7a9bd1747e03b2.json.gz',
            'tests/shopping-observation-retry/fixtures/actual-shopping-v57-r1/scope-observation-e777dc28ba0a4982ad62838bd4778dde.json.gz',
            'tests/shopping-observation-retry/fixtures/actual-shopping-v61-budget-r1/PROVENANCE.json',
            'tests/shopping-observation-retry/fixtures/actual-shopping-v61-budget-r1/failure-025e65cec0644bf8b293857c4fa63d6d900b53dcccba42b095f73d2739025c60-522a441e-194f-4c5b-9534-41a239206b23.json',
            'tests/shopping-observation-retry/fixtures/actual-shopping-v61-budget-r1/reply-48adfb5324fc48f8992fc3b3c089ffb33ca2c44f7a194da483d679be927d255e.json',
            'tests/shopping-observation-retry/fixtures/actual-shopping-v61-budget-r1/reply-4c5e9553163044a1b871e00404dad91e53aaa64d5d2f4f429b1605b2b9800567.json',
            'tests/shopping-observation-retry/fixtures/actual-shopping-v61-budget-r1/request-025e65cec0644bf8b293857c4fa63d6d900b53dcccba42b095f73d2739025c60.json',
            'tests/shopping-observation-retry/fixtures/actual-shopping-v61-budget-r1/request-48adfb5324fc48f8992fc3b3c089ffb33ca2c44f7a194da483d679be927d255e.json',
            'tests/shopping-observation-retry/fixtures/actual-shopping-v61-budget-r1/request-4c5e9553163044a1b871e00404dad91e53aaa64d5d2f4f429b1605b2b9800567.json',
            'tests/shopping-observation-retry/fixtures/actual-shopping-v61-budget-r1/web-load-wait-fbc8ee66c87545bca4fdd9297b4646c0.json',
            'tests/shopping-observation-retry/reference-v59/WebFlightSession.java.reference',
            'tests/shopping-observation-retry/reference-v62/WebFlightSession.java.reference',
            'tests/shopping-readonly-observation/FOOTER-HOST-VALIDATION.json',
            'tests/shopping-readonly-observation/fixtures/actual-shopping-v61-r1/PROVENANCE.json',
            'tests/shopping-readonly-observation/fixtures/actual-shopping-v61-r1/ax-first.json.gz',
            'tests/shopping-readonly-observation/fixtures/actual-shopping-v61-r1/ax-last.json.gz',
            'tests/shopping-readonly-observation/fixtures/actual-shopping-v61-r1/raw-first.json.gz',
            'tests/shopping-readonly-observation/fixtures/actual-shopping-v61-r1/raw-last.json.gz',
            'tests/shopping-readonly-observation/fixtures/actual-shopping-v61-r1/readonly_dom.js',
            'tests/shopping-readonly-observation/fixtures/quote-wire-boundary/PROVENANCE.json',
            'tests/shopping-readonly-observation/fixtures/quote-wire-boundary/reply-first.json.gz',
            'tests/ui-venus/FIXTURE.json',
            'tests/ui-venus/owner.txt',
            'tests/ui-venus/prompt.txt',
            'tests/ui-venus/screen.png',
            'tests/ui-venus/system.txt',
            'tests/web-booking-budget/BUDGET-HOST-VALIDATION.json',
            'tests/web-booking-budget/READINESS-HOST-VALIDATION.json',
            'tests/web-booking-budget/README.md',
            'tests/web-capture-ack/AckSessionProjection.header',
            'tests/web-dom-reuse/HOST-VALIDATION.json',
            'tests/web-dom-reuse/README.md',
            'tests/web-final-integration/HOST-VALIDATION.json',
            'tests/web-final-integration/README.md',
            'tests/web-flight/HOME-GOAL-COMPONENT-VALIDATION.json',
            'tests/web-flight/HOME-GOAL.md',
            'tests/web-flight/date-actual-fixtures/PROVENANCE.json',
            'tests/web-flight/date-actual-fixtures/actual-action.json.gz',
            'tests/web-flight/date-actual-fixtures/actual-capture.json.gz',
            'tests/web-flight/date-actual-fixtures/actual-fatal-frame.json.gz',
            'tests/web-flight/date-actual-fixtures/actual-scope.json.gz',
            'tests/web-flight/date-actual-fixtures/legacy-v62-WebFlightDomain.java.gz',
            'tests/web-flight/fixtures/actual-city-v61-r1/PROVENANCE.json',
            'tests/web-flight/fixtures/actual-city-v61-r1/raw-019f1826d6574784a26b5afffad63cc65ea3cea3f25a45e48bb7adaf5a961864.json.gz',
            'tests/web-flight/fixtures/actual-city-v61-r1/raw-0de358f0530542498aeafd61ae7f9679ab15e0f3cb7748acb82f85ee4d5a6e7e.json.gz',
            'tests/web-flight/fixtures/actual-city-v61-r1/raw-279a05b60a994d23a1ec6f36033ee7f2b2128d906c1b40f7b4e98530a7177232.json.gz',
            'tests/web-flight/fixtures/actual-city-v61-r1/scope-observation-7080bde351c04455bb74f1adc908e26b.json.gz',
            'tests/web-flight/fixtures/actual-city-v61-r1/scope-observation-abc97360b00f4ed5a9a55aead14482a3.json.gz',
            'tests/web-flight/fixtures/actual-city-v61-r1/scope-observation-dc3efe5a0806476c819ce44a6b78a963.json.gz',
            'tests/web-flight/fixtures/actual-city-v61-r1/step-05-action.json.gz',
            'tests/web-flight/fixtures/actual-city-v61-r1/web-action-ca0f174a3d0540989859d9ba837b2b09.json.gz',
            'tests/web-flight/reference-v61/WebFlightSession.java.reference',
            'tests/web-geometry-reuse/HOST-VALIDATION.json',
            'tests/web-geometry-reuse/README.md',
            'tests/web-initial-unavailable/HOST-VALIDATION.json',
            'tests/web-initial-unavailable/README.md',
            'tests/web-observation-timing/HOST-VALIDATION.json',
            'tests/web-observation-timing/README.md',
            'tests/web-pending-prompt/HOST-VALIDATION.json',
            'tests/web-pending-prompt/README.md',
            'tests/web-pre-dispatch/HOST-VALIDATION.json',
            'tests/web-readiness/HOST-VALIDATION.json',
            'tests/web-readiness/README.md',
            'tests/web-readiness/reference-5ad/WebFlightSession.java.reference',
            'tools/PHONE-ACCEPTANCE.md',
            'tools/PHONE-SUITE.md',
            'tools/fixtures/accelerator-logs/bolt-apps-v25.json',
            'tools/fixtures/accelerator-logs/bolt-calculator-v25.json',
            'tools/fixtures/accelerator-logs/bolt-gpu-historical.json',
            'tools/fixtures/accelerator-logs/bolt-npu-historical.json',
            'tools/suite-navigation-draft.json',
        ))
        # Fixed, observed H publication metadata. These are not compiler inputs.
        # Every named file remains on disk; no unknown filename is excluded.
        non_source_metadata = (
            'src/org/trillionnium/hepta/local/.hepta-lock-223abbfe13830a26ac23a8d4',
            'src/org/trillionnium/hepta/local/.hepta-lock-3b5468af75a45f05cd24981f',
            'tests/gemma4-visual/.hepta-lock-0c1f19436c557ac702c65992',
            'tests/gemma4-visual/.hepta-lock-13b0855c790838d1b322211d',
            'tests/gemma4-visual/.hepta-lock-165c3682e448cb9e5c7e43a0',
            'tests/gemma4-visual/.hepta-lock-8630fa11cb1cabc5272ef7a8',
            'tests/gemma4-visual/.hepta-lock-8de983dfbebf3a114a6cb586',
            'tests/gemma4-visual/.hepta-lock-b3c0f7bced7d7e0697723f09',
            'tests/gemma4-visual/.hepta-lock-b7760469d929f980718d9a85',
            'tests/gemma4-visual/.hepta-lock-c6fc2108389d07c0d6ad423e',
            'tests/gemma4-visual/.hepta-lock-db07d2b30069d7f23b93aee9',
            'tests/gemma4-visual/.hepta-lock-eb31098b6fc0784eec02e9e0',
            'tests/gemma4-visual/.hepta-lock-f1a6f8be902d2bdd264fa6f6',
            'tests/gemma4-visual/fixtures/.hepta-lock-265388cb1abf3db88dc5a7a2',
            'tests/local-model-settings-visual/.hepta-lock-8036fceda34c889aaa440983',
            'tests/mobi047-bundle-import/.hepta-lock-eb31098b6fc0784eec02e9e0',
            'tools/.hepta-lock-da93cbfa252e7dc0376d126f',
            'tests/main-ui-permission/.hepta-lock-eb31098b6fc0784eec02e9e0',
            'tests/notes-task-info-reader/.hepta-lock-eb31098b6fc0784eec02e9e0',
            'tests/observation-diagnostics/.hepta-lock-eb31098b6fc0784eec02e9e0',
            'tests/profile-permission-initialization/.hepta-lock-eb31098b6fc0784eec02e9e0',
        )
        for relative in non_source_metadata:
            metadata = ROOT / relative
            if metadata.exists() or metadata.is_symlink():
                state = metadata.lstat()
                if (not stat.S_ISREG(state.st_mode) or stat.S_IMODE(state.st_mode) != 0o600
                        or state.st_nlink != 1 or metadata.read_bytes() != b""):
                    raise RuntimeError("Fixed tool publication metadata differs")
                paths.discard(metadata)
        if any(p.is_symlink() for p in paths): raise RuntimeError("Host inputs must not be symbolic links")
        return [{"path":str(p.relative_to(ROOT)),"sha256":hashlib.sha256(p.read_bytes()).hexdigest()}
                for p in sorted(paths)]
    report["source_inputs"]=all_inputs()

    def run(name,command,timeout=180):
        started=time.monotonic()
        result=subprocess.run([str(x) for x in command],cwd=ROOT,capture_output=True,timeout=timeout,check=False)
        (out/(name+".stdout")).write_bytes(result.stdout)
        (out/(name+".stderr")).write_bytes(result.stderr)
        row={"name":name,"exit_code":result.returncode,"elapsed_s":time.monotonic()-started,
             "stdout_sha256":hashlib.sha256(result.stdout).hexdigest(),"stderr_sha256":hashlib.sha256(result.stderr).hexdigest()}
        report["checks"].append(row)
        if result.returncode:
            raise RuntimeError(name+" failed: "+result.stderr.decode("utf-8","replace")[-4000:])
        return result

    try:
        json_jar=args.json_jar.expanduser().absolute()
        if json_jar.is_symlink() or not json_jar.is_file():
            raise RuntimeError("Existing regular pinned host JSON JAR required")
        json_bytes=json_jar.read_bytes()
        json_digest=hashlib.sha256(json_bytes).hexdigest()
        if len(json_bytes)!=78332 or json_digest!="3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed":
            raise RuntimeError("Pinned org.json 20240303 host dependency differs")
        java_home=Path(java).resolve().parent.parent
        run("mobi047-native-packaging",[sys.executable,"-B",ROOT/"tools/test_mobi047_native_packaging.py",
            "--out",out/"mobi047-native-packaging"])
        mobi_raw=(out/"mobi047-native-packaging/RESULT.json").read_bytes()
        mobi_gate=json.loads(mobi_raw)
        if (mobi_gate.get("schema")!="hepta.mobi047.native-host.v1" or mobi_gate.get("all_pass") is not True
                or mobi_gate.get("sources_unchanged") is not True or mobi_gate.get("phone_operations")!=0
                or mobi_gate.get("model_inference_performed") is not False or mobi_gate.get("android_execution_qualified") is not False
                or mobi_gate.get("case_count")!=46 or mobi_gate.get("protocol_cases")!=62 or mobi_gate.get("runtime_members")!=11
                or mobi_gate.get("tls_allocations")!=272 or mobi_gate.get("tls_frees")!=272 or mobi_gate.get("tls_thread_exits")!=136):
            raise RuntimeError("Mobi047 native gate must prove the fixed host cases without claiming phone inference")
        mobi_commands=mobi_gate.get("commands")
        if type(mobi_commands) is not list or len(mobi_commands)!=6 or any(row.get("returncode")!=0 for row in mobi_commands):
            raise RuntimeError("Mobi047 native gate did not execute all six actual host commands")
        before_by_path={row["path"]:row for row in report["source_inputs"]}
        for row in mobi_gate.get("source_inputs",[]):
            member=ROOT/row["path"]
            raw=member.read_bytes()
            if (member.is_symlink() or not member.is_file() or len(raw)!=row["bytes"]
                    or hashlib.sha256(raw).hexdigest()!=row["sha256"]
                    or before_by_path.get(row["path"],{}).get("sha256")!=row["sha256"]):
                raise RuntimeError("Mobi047 native input lacks identical complete outer-gate provenance")
        if not mobi_gate.get("source_inputs"):
            raise RuntimeError("Mobi047 native complete inputs are missing")
        report["mobi047_native_gate"]={"path":"mobi047-native-packaging/RESULT.json","bytes":len(mobi_raw),
            "sha256":hashlib.sha256(mobi_raw).hexdigest(),"cases":46,"protocol_cases":62,
            "tls_allocations":272,"tls_frees":272,"tls_thread_exits":136,
            "phone_operations":0,"native_model_executed":False}
        from native_lifecycle_checks import run_checks as run_native_lifecycle_checks
        run_native_lifecycle_checks(ROOT,out,run,report)
        from mobi047_startup_checks import run_checks as run_mobi047_startup_checks
        run_mobi047_startup_checks(ROOT,out,run,report,java_home,json_jar)
        from mobi047_prefill_checks import run_checks as run_mobi047_prefill_checks
        run_mobi047_prefill_checks(ROOT,out,run,report,java_home,json_jar)
        from phone076_checks import run_checks as run_phone076_checks
        run_phone076_checks(ROOT,out,run,report,java_home,json_jar)
        from private_write_timing_checks import run_checks as run_private_write_timing_checks
        run_private_write_timing_checks(ROOT,out,run,report,java_home)
        run("managed-profile-notes",[sys.executable,"-B",ROOT/"tests/managed-profile-notes/run_notes_ownership.py",
            "--source",ROOT,"--output",out/"managed-profile-notes","--java-home",java_home,"--json-jar",json_jar])
        managed_notes=json.loads((out/"managed-profile-notes/RESULT.json").read_text())
        if (managed_notes.get("all_pass") is not True or managed_notes.get("inputs_unchanged") is not True
                or managed_notes.get("phone_contacted") is not False
                or managed_notes.get("model_inference_performed") is not False
                or [(row.get("test"),row.get("cases"),row.get("assertions")) for row in managed_notes.get("summaries",[])]
                    != [("ProfileBrokerHostTest",47,449),("ProfileRootRefusalHostTest",57,591),("ProfileNotesOwnershipHostTest",24,355)]):
            raise RuntimeError("Managed Notes original-leaf/root-cookie host gate differs")
        run("managed-notes-owner",[sys.executable,"-B",ROOT/"tests/managed-profile-notes/run_notes_owner.py",
            "--source",ROOT,"--output",out/"managed-notes-owner","--java-home",java_home,"--json-jar",json_jar])
        managed_owner=json.loads((out/"managed-notes-owner/RESULT.json").read_text())
        if (managed_owner.get("all_pass") is not True or managed_owner.get("source_unchanged") is not True
                or managed_owner.get("phone_operations")!=0 or managed_owner.get("android_runtime") is not False
                or managed_owner.get("model_inference") is not False or managed_owner.get("business_verified") is not False
                or managed_owner.get("case_count")!=13 or managed_owner.get("assertions")!=101):
            raise RuntimeError("Managed Notes explicit owner/selection/settings host gate differs")


        run("profile-cleanup-sampling",[sys.executable,"-B",ROOT/"tests/profile-cleanup-sampling/run_candidate.py",
            "--source",ROOT,"--output",out/"profile-cleanup-sampling","--java-home",java_home,"--json-jar",json_jar])
        cleanup_sampling_raw=(out/"profile-cleanup-sampling/RESULT.json").read_bytes()
        cleanup_sampling=json.loads(cleanup_sampling_raw)
        if (cleanup_sampling.get("all_pass") is not True or cleanup_sampling.get("source_inputs_unchanged") is not True
                or cleanup_sampling.get("fixture_kind")!="synthetic_complete_public_recents"
                or cleanup_sampling.get("original_task_fixture_used") is not False
                or cleanup_sampling.get("phone_operations")!=0
                or cleanup_sampling.get("sampling",{}).get("assertions")!=55
                or cleanup_sampling.get("diagnostics",{}).get("assertions")!=14
                or cleanup_sampling.get("failure_snapshot",{}).get("all_pass") is not True
                or cleanup_sampling.get("failure_snapshot",{}).get("phone_operations")!=0
                or cleanup_sampling.get("failure_snapshot",{}).get("old_race_demonstrated") is not True
                or cleanup_sampling.get("failure_snapshot",{}).get("unchanged_normal_cleanup_cases")!=35
                or cleanup_sampling.get("failure_snapshot",{}).get("new_snapshot_cases")!=12
                or cleanup_sampling.get("normal_capture",{}).get("all_pass") is not True
                or cleanup_sampling.get("normal_capture",{}).get("cases")!=9
                or cleanup_sampling.get("normal_capture",{}).get("assertions")!=11
                or cleanup_sampling.get("normal_capture",{}).get("case_names_sha256")!="087d4418ea7a3702f9ba876a3c43f8dad07e92e535c5551e91c801481124585f"
                or cleanup_sampling.get("normal_capture",{}).get("actual_comparator_executed") is not True
                or cleanup_sampling.get("normal_capture",{}).get("complete_request_executed") is not False
                or cleanup_sampling.get("normal_capture",{}).get("legacy_path_replayed") is not False
                or cleanup_sampling.get("normal_capture",{}).get("private_originals_used") is not False
                or cleanup_sampling.get("normal_capture",{}).get("phone_operations")!=0):
            raise RuntimeError("profile cleanup candidate regression contract differs")
        report["profile_cleanup_sampling_gate"]={"bytes":len(cleanup_sampling_raw),
            "sha256":hashlib.sha256(cleanup_sampling_raw).hexdigest(),
            "sampling":cleanup_sampling["sampling"],"diagnostics":cleanup_sampling["diagnostics"],
            "failure_snapshot":cleanup_sampling["failure_snapshot"],"normal_capture":cleanup_sampling["normal_capture"]}
        if not (java_home/"bin/javac").is_file():
            raise RuntimeError("The selected Java runtime must have its full JDK javac for the mandatory audit gates")
        report["host_json_dependency"]={"path":str(json_jar),"bytes":len(json_bytes),"sha256":json_digest,
                                       "downloaded_by_canonical_runner":False}
        report["additional_gate_java_home"]=str(java_home)
        classes=out/"classes"; classes.mkdir()
        fixtures=out/"grammar"; fixtures.mkdir()
        web_fixture_source=ROOT/"tests/web-flight/legacy-boundary/WebFlightDomain.java"
        web_fixture_raw=web_fixture_source.read_bytes()
        web_fixture_compile=out/"WebTaskDomain.java"
        if sources.count(web_fixture_source)!=1 or hashlib.sha256(web_fixture_raw).hexdigest()!=next(
                r["sha256"] for r in report["source_inputs"] if r["path"]==str(web_fixture_source.relative_to(ROOT))):
            raise RuntimeError("Exact original Web type-boundary source required")
        web_fixture_compile.write_bytes(web_fixture_raw)
        if web_fixture_compile.read_bytes()!=web_fixture_raw:
            raise RuntimeError("Web type-boundary compiler copy changed")
        compile_sources=[web_fixture_compile if p==web_fixture_source else p for p in sources]
        report["web_fixture_compiler_copy"]={"source_path":str(web_fixture_source.relative_to(ROOT)),
            "compiler_path":str(web_fixture_compile),"bytes":len(web_fixture_raw),
            "sha256":hashlib.sha256(web_fixture_raw).hexdigest(),"byte_identical":True}
        # Local type-only compiler copies for this legacy pure gate. Actual
        # calendar producers and capabilities are exercised by separate gates.
        native_fixture_source=ROOT/"tests/native-app/legacy-boundary/NativeAppSession.java"
        native_fixture_raw=native_fixture_source.read_bytes()
        native_fixture_qualified=automatic_boundary.detail_scroll_session_predecessor(ROOT,native_fixture_raw)
        if (compile_sources.count(native_fixture_source)!=1
                or hashlib.sha256(native_fixture_qualified).hexdigest()!="3fff6e7e892adca8a9e895a852447f55237124e6545c1fb3aa2c9b047a0e3ddd"
                or b"class CalendarOffer" in native_fixture_raw):
            raise RuntimeError("Exact original refusing NativeAppSession boundary required")
        calendar_offer_port=b"""
    /** Type-only calendar grammar shape; no Offer or grammar can be created. */
    static final class CalendarOffer {
        final NativeCalendarDateEnvelope source=null;
        final CalendarGrammar protocol=null;
        private CalendarOffer(){throw unavailable();}
        void claimGrammar(TaskAuthorization.Frame owner)throws Exception{throw unavailable();}
        void close(){throw unavailable();}
    }
    static final class CalendarGrammar {
        final String grammar=null,grammarSha256=null;
        private CalendarGrammar(){throw unavailable();}
    }
"""
        final_class_end=native_fixture_raw.rfind(b"\n}")
        if final_class_end<0 or native_fixture_raw[final_class_end:].strip()!=b"}":
            raise RuntimeError("Exact final NativeAppSession class boundary required")
        native_fixture_compile_raw=(native_fixture_raw[:final_class_end]
            +calendar_offer_port+native_fixture_raw[final_class_end:])
        if native_fixture_compile_raw.replace(calendar_offer_port,b"",1)!=native_fixture_raw:
            raise RuntimeError("Calendar shape must preserve the original session byte-for-byte")
        intent_source=source_dir/"NativeCalendarDateIntent.java"
        intent_original=intent_source.read_bytes()
        intent_constants=b'    static final String SCHEMA="hepta.native-calendar-select-date.v3",ACTION="calendar.select_date";'
        if intent_original.splitlines().count(intent_constants)!=1:
            raise RuntimeError("Actual calendar schema/action constants differ")
        calendar_ports=out/"calendar-legacy-types";calendar_ports.mkdir()
        generated_calendar=[
            (calendar_ports/"NativeAppSession.java",native_fixture_compile_raw),
            (calendar_ports/"NativeCalendarDateEnvelope.java",b"""package org.trillionnium.hepta.local;
final class NativeCalendarDateEnvelope {
    final NativeAppEvidence.Frame facts=null;
    private NativeCalendarDateEnvelope(){throw new UnsupportedOperationException("No calendar envelope in legacy pure gate");}
}
"""),
            (calendar_ports/"NativeCalendarDateIntent.java",b"""package org.trillionnium.hepta.local;
final class NativeCalendarDateIntent {
"""+intent_constants+b"""
    private NativeCalendarDateIntent(){throw new UnsupportedOperationException("No calendar intent in legacy pure gate");}
}
""")]
        for generated_path,generated_raw in generated_calendar:
            with generated_path.open("xb") as stream:stream.write(generated_raw)
        if any(source_dir/name in compile_sources for name in
                ("NativeCalendarDateIntent.java","NativeCalendarDateEnvelope.java")):
            raise RuntimeError("Actual and type-only calendar sources cannot coexist in this gate")
        compile_sources=[generated_calendar[0][0] if p==native_fixture_source else p for p in compile_sources]
        compile_sources += [p for p,_ in generated_calendar[1:]]
        def calendar_ref(path,raw):
            return {"path":str(path),"bytes":len(raw),"sha256":hashlib.sha256(raw).hexdigest()}
        report["calendar_fixture_compiler_copy"]={
            "original_session":calendar_ref(native_fixture_source,native_fixture_raw),
            "constant_source":calendar_ref(intent_source,intent_original),
            "constant_declaration_sha256":hashlib.sha256(intent_constants).hexdigest(),
            "inserted_session_shape_sha256":hashlib.sha256(calendar_offer_port).hexdigest(),
            "original_session_bytes_reversible":True,
            "generated":[calendar_ref(p,raw) for p,raw in generated_calendar],
            "constructors_private_and_throwing":True,"calendar_methods_always_throw":True,
            "model_request_created":False,"calendar_offer_created":False,
            "calendar_permit_created":False,"calendar_behavior_executed":False}
        run("java-compile",compiler+["--release","8","-encoding","UTF-8","-Xlint:all","-Werror","-d",classes,*compile_sources,*tests])
        if web_fixture_compile.read_bytes()!=web_fixture_raw:
            raise RuntimeError("Web type-boundary compiler copy changed during javac")
        for test in tests:
            name=test.stem
            command=[java,"-cp",classes,name]
            if name in ("DecisionGrammarHostTest","AppCatalogueHostTest","RepeatActionGuardHostTest","ScrollGrammarHostTest","SameStateNoEffectGuardHostTest","ObservedAppLabelsHostTest"):command.append(fixtures)
            if name=="LastModelDecisionProjectionHostTest":command.append(ROOT/"tests/last-model-decision")
            run(name,command)
        run("grammar-recognition",[sys.executable,ROOT/"tests/action-grammar/test_decision_grammar.py",fixtures])
        run("app-label-grammar-recognition",[sys.executable,ROOT/"tests/action-grammar/test_app_label_grammar.py",fixtures])
        run("scroll-grammar-recognition",[sys.executable,ROOT/"tests/action-grammar/test_scroll_grammar.py",fixtures])
        run("completion-protocol",[sys.executable,ROOT/"tests/action-grammar/test_completion_protocol.py",fixtures])
        run("same-state-no-effect-grammar",[sys.executable,ROOT/"tests/action-grammar/test_same_state_no_effect_grammar.py",fixtures])
        run("background-client",[sys.executable,"-B",ROOT/"tests/background-session/run_host_tests.py",
            "--source",ROOT,"--output",out/"background-client","--release8"])
        run("background-launch-isolation",[sys.executable,"-B",ROOT/"tests/background-launch-isolation/run_host_tests.py",
            "--source",ROOT,"--output",out/"background-launch-isolation","--release8"])
        run("qualification-scope",[sys.executable,ROOT/"tests/qualification-scope/run_host_tests.py",
            "--source",ROOT,"--output",out/"qualification-scope","--release8"])
        run("observation-pipeline",[sys.executable,"-B",ROOT/"tests/observation-pipeline/run_host_tests.py",
            "--source",ROOT,"--output",out/"observation-pipeline","--release8"])
        run("owner-authorization",[sys.executable,"-B",ROOT/"tests/owner-authorization/run_host_tests.py",
            "--source",ROOT,"--output",out/"owner-authorization","--release8"])
        run("owner-grammar",[sys.executable,"-B",ROOT/"tests/owner-grammar/run_host_tests.py",
            "--source",ROOT,"--output",out/"owner-grammar","--release8"])
        run("ime-submit",[sys.executable,"-B",ROOT/"tests/ime-submit/run_host_tests.py",
            "--source",ROOT,"--output",out/"ime-submit","--release8"])
        run("fixed-intent-tools",[sys.executable,"-B",ROOT/"tests/fixed-intent-tools/run_host_tests.py",
            "--source",ROOT/"src/org/trillionnium/hepta/background/FixedIntentTools.java","--out",out/"fixed-intent-tools","--release8"])
        run("fixed-intent-integration",[sys.executable,"-B",ROOT/"tests/fixed-intent-tools/run_integration_tests.py",
            "--source",ROOT,"--output",out/"fixed-intent-integration","--release8"])
        run("background-permission",[sys.executable,"-B",ROOT/"tests/background-permission/run_host_tests.py",
            "--source",ROOT,"--output",out/"background-permission","--release8"])
        run("background-permission-session",[sys.executable,"-B",ROOT/"tests/background-permission/run_session_tests.py",
            "--source",ROOT,"--output",out/"background-permission-session","--release8"])
        run("runtime-config-ui",[sys.executable,"-B",ROOT/"tests/runtime-config-ui/run_host_tests.py",
            "--source",ROOT,"--output",out/"runtime-config-ui","--release8"])
        run("local-model-settings",[sys.executable,"-B",ROOT/"tests/local-model-settings/run_host.py",
            "--source",ROOT,"--output",out/"local-model-settings","--java-home",java_home,"--json-jar",json_jar])
        settings_raw=(out/"local-model-settings/RESULT.json").read_bytes()
        settings_gate=json.loads(settings_raw)
        if (settings_gate.get("schema")!="hepta.local-model-settings-host-gate.v1"
                or settings_gate.get("all_pass") is not True or settings_gate.get("inputs_unchanged") is not True
                or settings_gate.get("java_release_api_check") is not True
                or settings_gate.get("full_production_engine_and_transaction") is not True
                or settings_gate.get("phone_operations")!=0 or settings_gate.get("native_model_executed") is not False):
            raise RuntimeError("Local model settings host gate receipt differs")
        if set(settings_gate.get("cases",{}))!={"transaction","generation","context_files"}:
            raise RuntimeError("Local model settings case groups differ")
        for name,count,assertions in (("transaction",43,196),("generation",15,100),("context_files",8,36)):
            actual=settings_gate.get("cases",{}).get(name,{})
            original=json.loads((out/"local-model-settings"/(name+"-cases")/"RESULT.json").read_bytes())
            if (actual!=original or actual.get("passed") is not True
                    or type(actual.get("cases")) is not int or actual["cases"]!=count
                    or type(actual.get("assertions")) is not int or actual["assertions"]!=assertions):
                raise RuntimeError("Local model settings original cases differ: "+name)
        report["local_model_settings_gate"]={"bytes":len(settings_raw),"sha256":hashlib.sha256(settings_raw).hexdigest(),
            "cases":settings_gate["cases"]}
        run("local-model-settings-visual",[sys.executable,"-B",ROOT/"tests/local-model-settings-visual/run_host.py",
            "--source",ROOT,"--output",out/"local-model-settings-visual","--java-home",java_home,"--json-jar",json_jar],timeout=360)
        visual_raw=(out/"local-model-settings-visual/RESULT.json").read_bytes()
        visual_gate=json.loads(visual_raw)
        if (visual_gate.get("schema")!="hepta.local-model-settings-visual-host-gate.v1"
                or visual_gate.get("all_pass") is not True or visual_gate.get("inputs_unchanged") is not True
                or visual_gate.get("original_settings_cases_retained") is not True
                or visual_gate.get("actual_settings_and_runtime_router") is not True
                or visual_gate.get("view_inventory_and_positive_model_loading_are_host_ports") is not True
                or type(visual_gate.get("phone_operations")) is not int or visual_gate["phone_operations"]!=0
                or visual_gate.get("native_model_executed") is not False
                or visual_gate.get("positive_backend_qualified") is not False):
            raise RuntimeError("Visual settings and runtime routing host scope or receipt differs")
        if ([row.get("name") for row in visual_gate.get("stages",[])]!=["javac-version","original-settings","compile","visual-settings"]
                or any(type(row.get("exit_code")) is not int or row["exit_code"]!=0 for row in visual_gate["stages"])):
            raise RuntimeError("Visual settings mandatory compile/run stages differ")
        visual_cases=visual_gate.get("cases",{})
        visual_rows=visual_cases.get("case_results")
        if (visual_cases.get("schema")!="hepta.local-model-settings-visual-cases.v1"
                or visual_cases.get("passed") is not True
                or type(visual_cases.get("cases")) is not int or visual_cases["cases"]!=34
                or type(visual_cases.get("assertions")) is not int or visual_cases["assertions"]!=289
                or type(visual_rows) is not list or len(visual_rows)!=34
                or any(type(row) is not dict or row.get("passed") is not True
                    or type(row.get("name")) is not str or type(row.get("assertions")) is not int
                    or row["assertions"]<1 for row in visual_rows)
                or sum(row["assertions"] for row in visual_rows)!=289):
            raise RuntimeError("Visual settings exact original/new case assertions differ")
        visual_names=[row["name"] for row in visual_rows]
        visual_names_sha=hashlib.sha256(json.dumps(visual_names,ensure_ascii=False,separators=(",",":")).encode()).hexdigest()
        visual_contract=json.loads((ROOT/"tests/local-model-settings-visual/CASE-CONTRACT.json").read_bytes())
        if (len(set(visual_names))!=34 or visual_names_sha!="c23f4eadad7bea93bd82d259be7546f75e1e757b4e8db32c81cb932e90926d25"
                or visual_gate.get("case_names_sha256")!=visual_names_sha
                or visual_contract.get("schema")!="hepta.local-model-settings-visual-case-contract.v1"
                or visual_contract.get("case_schema")!=visual_cases["schema"]
                or visual_contract.get("cases")!=22 or visual_contract.get("assertions")!=169
                or visual_contract.get("names")!=visual_names[:22]
                or json.loads((out/"local-model-settings-visual/cases/RESULT.json").read_bytes())!=visual_cases
                or json.loads((out/"local-model-settings-visual/visual-settings.stdout").read_bytes())!=visual_cases):
            raise RuntimeError("Visual settings case identity or actual Java output differs")
        visual_extension=json.loads((ROOT/"tests/local-model-settings-visual/OBSERVE-CASE-CONTRACT.json").read_bytes())
        if (sum(row["assertions"] for row in visual_rows[:22])!=169
                or hashlib.sha256(json.dumps(visual_names[:22],ensure_ascii=False,separators=(",",":")).encode()).hexdigest()!=
                    "7afd16285a00eb25340ef178f2b9c11b2e036e8bde8bd810e5c3d1ddc31adf73"
                or visual_extension.get("schema")!="hepta.local-model-settings-lfm3-observe-case-contract.v1"
                or visual_extension.get("cases")!=8 or visual_extension.get("assertions")!=74
                or visual_extension.get("names")!=visual_names[22:30]
                or sum(row["assertions"] for row in visual_rows[22:30])!=74
                or visual_gate.get("original_visual_cases_retained")!={"cases":22,"assertions":169}
                or visual_gate.get("lfm3_observation_extension")!={"cases":8,"assertions":74}):
            raise RuntimeError("Original GUI or LFM3 observation case/assertion boundaries differ")
        visual_tools=json.loads((ROOT/"tests/local-model-settings-visual/TOOLS-CASE-CONTRACT.json").read_bytes())
        if (visual_tools.get("schema")!="hepta.local-model-settings-lfm3-tools-case-contract.v1"
                or visual_tools.get("cases")!=4 or visual_tools.get("assertions")!=46
                or visual_tools.get("names")!=visual_names[30:]
                or sum(row["assertions"] for row in visual_rows[30:])!=46
                or visual_gate.get("lfm3_tools_extension")!={"cases":4,"assertions":46}):
            raise RuntimeError("Closed LFM3 tools case/assertion boundaries differ")
        if (type(visual_cases.get("phone_operations")) is not int or visual_cases["phone_operations"]!=0
                or visual_cases.get("native_model_executed") is not False or visual_cases.get("positive_backend_qualified") is not False
                or any(visual_cases.get(key) is not True for key in ("actual_owner_button_methods",
                    "actual_application_idle_methods","actual_service_controller_factory","actual_settings_transaction_and_engine",
                    "actual_runtime_generation_binding","same_service_and_controller_roundtrip",
                    "positive_weight_verification_is_host_boundary","vlm_model_loading_is_host_boundary",
                    "actual_negative_asset_and_hash_checks","android_view_and_inventory_are_host_boundaries"))):
            raise RuntimeError("Visual settings actual methods or explicit host boundary differs")
        engine_boundary=visual_gate.get("engine_host_type_boundary",{})
        if (any(engine_boundary.get(key) is not True for key in ("only_class_final_removed",
                "all_fields_and_method_bodies_unchanged","unmodified_final_engine_executed_in_original_gate"))
                or engine_boundary.get("original_sha256")!=hashlib.sha256((ROOT/"src/org/trillionnium/hepta/local/LocalModelEngine.java").read_bytes()).hexdigest()):
            raise RuntimeError("Visual settings unmodified production Engine identity differs")
        original_visual_settings=json.loads((out/"local-model-settings-visual/original-settings/RESULT.json").read_bytes())
        if (original_visual_settings.get("all_pass") is not True or original_visual_settings.get("inputs_unchanged") is not True
                or set(original_visual_settings.get("cases",{}))!={"transaction","generation","context_files"}):
            raise RuntimeError("Visual routing gate did not retain the complete original settings gate")
        for name,count,assertions in (("transaction",43,196),("generation",15,100),("context_files",8,36)):
            original_case=original_visual_settings["cases"][name]
            if (original_case.get("passed") is not True or type(original_case.get("cases")) is not int
                    or original_case["cases"]!=count or type(original_case.get("assertions")) is not int
                    or original_case["assertions"]!=assertions):
                raise RuntimeError("Visual routing gate original settings case contract differs: "+name)
        visual_inputs=visual_gate.get("source_inputs")
        if type(visual_inputs) is not list or not visual_inputs:
            raise RuntimeError("Visual settings actual source and tool pins missing")
        visual_input_paths=set()
        for item in visual_inputs:
            path=Path(item["path"])
            if not path.is_absolute() or path.is_symlink() or str(path) in visual_input_paths:
                raise RuntimeError("Visual settings duplicate or aliased input")
            visual_input_paths.add(str(path));data=path.read_bytes()
            if len(data)!=item["bytes"] or hashlib.sha256(data).hexdigest()!=item["sha256"]:
                raise RuntimeError("Visual settings source or tool changed after its gate")
        report["local_model_settings_visual_gate"]={"bytes":len(visual_raw),
            "sha256":hashlib.sha256(visual_raw).hexdigest(),"cases":visual_cases,
            "case_names_sha256":visual_names_sha,"original_settings_cases_retained":True}
        run("background-broker",[sys.executable,"-B",ROOT/"tests/background-broker/run_host_checks.py",
            "--java",java,"--javac",shutil.which("javac"),"--out",out/"background-broker"])
        run("public-screen-lease",[sys.executable,"-B",ROOT/"tests/public-screen-lease/run_host.py",
            "--source",ROOT,"--output",out/"public-screen-lease","--java-home",java_home])
        screen_raw=(out/"public-screen-lease/RESULT.json").read_bytes()
        screen=json.loads(screen_raw);screen_test=screen.get("test",{})
        if (screen.get("schema")!="hepta.public-screen-lease-host-run.v1" or screen.get("passed") is not True
                or screen.get("phone_operations")!=0 or screen.get("android_power_api_executed") is not False
                or screen.get("inputs_before")!=screen.get("inputs_after")
                or [row.get("name") for row in screen.get("stages",[])]!=["compile","screen-lease","initial-readiness"]
                or any(type(row.get("exit_code")) is not int or row["exit_code"]!=0 for row in screen.get("stages",[]))
                or screen_test.get("schema")!="hepta.public-screen-lease-host.v1" or screen_test.get("all_pass") is not True
                or type(screen_test.get("cases")) is not int or screen_test["cases"]!=42
                or type(screen_test.get("assertions")) is not int or screen_test["assertions"]!=85
                or screen_test.get("phone_operations")!=0 or screen_test.get("android_power_api_executed") is not False):
            raise RuntimeError("Actual isolated screen-lease host contract differs")
        screen_names=screen_test.get("case_names")
        if (type(screen_names) is not list or len(screen_names)!=42 or len(set(screen_names))!=42
                or any(type(name) is not str or not name for name in screen_names)
                or hashlib.sha256("\n".join(screen_names).encode()).hexdigest()!=
                    "65e0331d44e95ad29dbdf4e533dd64bd68e6567e82439a5b29371a02528318af"
                or json.loads((out/"public-screen-lease/screen-lease.stdout").read_bytes())!=screen_test):
            raise RuntimeError("Screen-lease original case names or raw receipt differ")
        initial=screen.get("initial_readiness_test",{});initial_names=initial.get("case_names")
        if (initial.get("schema")!="hepta.public-screen-initial-readiness-host.v1" or initial.get("all_pass") is not True
                or type(initial.get("cases")) is not int or initial["cases"]!=25
                or type(initial.get("assertions")) is not int or initial["assertions"]!=68
                or initial.get("phone_operations")!=0 or initial.get("android_power_api_executed") is not False
                or type(initial_names) is not list or len(initial_names)!=25 or len(set(initial_names))!=25
                or any(type(name) is not str or not name for name in initial_names)
                or hashlib.sha256("\n".join(initial_names).encode()).hexdigest()!=
                    "24f9b3dc06329b6af33eec47640a51491564e6ef13770100cd40348e37e2964b"
                or json.loads((out/"public-screen-lease/initial-readiness.stdout").read_bytes())!=initial):
            raise RuntimeError("Initial screen readiness case names or raw receipt differ")
        report["public_screen_lease_gate"]={"bytes":len(screen_raw),"sha256":hashlib.sha256(screen_raw).hexdigest(),
            "test":screen_test,"initial_readiness_test":initial}
        run("main-ui-permission",[sys.executable,"-B",ROOT/"tests/main-ui-permission/run_host.py",
            "--source",ROOT,"--output",out/"main-ui-permission","--java-home",java_home,"--json-jar",json_jar])
        run("python-tools",[sys.executable,"-m","unittest","discover","-s","tools","-p","test_*.py","-v"])
        run("mobimind-private-staging",[sys.executable,"-m","unittest","discover","-s",
            ROOT/"provenance/mobimind-app-only-r1/tests","-p","test_*.py","-v"])
        run("ui-venus-q4_0-provenance",[sys.executable,ROOT/"tests/test_ui_venus_q4_0_runtime.py"])
        for source in sorted((ROOT/"native/tests").glob("*.c")):
            binary=out/source.stem
            run(source.stem+"-compile",[cc,"-std=c11","-Wall","-Wextra","-Werror","-O2","-I"+str(ROOT/"native"),source,"-o",binary])
            arguments=["--self-test"] if source.stem=="sha256_probe" else []
            run(source.stem,[binary,*arguments],timeout=30)
            if source.stem=="sha256_probe":
                run("sha256-hashlib-differential",[sys.executable,ROOT/"native/tests/test_sha256.py","--probe",binary])
        sys.path.insert(0,str(ROOT/"native"))
        from generate_adapter import generate
        generated=out/"native-generated"; generated.mkdir()
        report["native_adapter"]=generate(ROOT,generated)
        run("native-adapter-syntax",[cc,"-std=c11","-Wall","-Wextra","-Werror","-fsyntax-only",
            "-I"+str(ROOT/"native/vendor"),"-I"+str(ROOT/"native"),"-I"+str(generated),ROOT/"native/probe-worker.c"])
        run("private-prompt-evidence",[sys.executable,ROOT/"native/tests/test_prompt_evidence.py"])
        run("task-worker-native-lifecycle",[sys.executable,ROOT/"native/tests/test_warm_runtime.py"])
        run("sdk-generate-exception-boundary",[sys.executable,ROOT/"native/tests/test_sdk_exception_boundary.py"])
        run("profile-sampler",[sys.executable,"-B",ROOT/"native/tests/test_profile_sampler.py",
            "--source",ROOT,"--output",out/"profile-sampler"])
        run("notes-completion-evidence",[sys.executable,"-B",ROOT/"tests/completion/test_notes_completion.py",
            "--java",java,"--report",out/"notes-completion-evidence"/"VALIDATION.json","--release8"])
        run("task-completion",[sys.executable,"-B",ROOT/"tests/completion/run_host_tests.py",
            "--source",ROOT,"--output",out/"task-completion","--release8"])
        run("calculator-completion-pure",[sys.executable,"-B",ROOT/"tests/calculator-completion/run_host_tests.py",
            "--source",ROOT,"--output",out/"calculator-completion-pure","--release8"])
        run("observation-collection",[sys.executable,"-B",ROOT/"tests/observation-collection/run_host_tests.py",
            "--source",ROOT,"--output",out/"observation-collection","--release8"])
        run("notes-owner-intent",[sys.executable,"-B",ROOT/"tests/notes-owner-intent/run_host_tests.py",
            "--source",ROOT,"--output",out/"notes-owner-intent","--release8"])
        run("notes-task-info-reader",[sys.executable,"-B",ROOT/"tests/notes-task-info-reader/run_host.py",
            "--source",ROOT,"--output",out/"notes-task-info-reader","--java-home",java_home,"--json-jar",json_jar])
        notes_raw=(out/"notes-task-info-reader/RESULT.json").read_bytes()
        notes_gate=json.loads(notes_raw)
        notes_fixture={"path":str(ROOT/"tests/notes-task-info-reader/synthetic-notes-census.json"),
            "bytes":18714,"sha256":"8b44610ab210e5882d5de0cb61583992ccb626ed021b63af277f47407c3af201"}
        if (notes_gate.get("schema")!="hepta.notes-task-info-reader-gate.v2"
                or notes_gate.get("all_pass") is not True or notes_gate.get("inputs_unchanged") is not True
                or notes_gate.get("framework_and_binder_fixtures_synthetic") is not True
                or notes_gate.get("android_runtime") is not False or notes_gate.get("hardware_qualification_claimed") is not False
                or type(notes_gate.get("phone_operations")) is not int or notes_gate["phone_operations"]!=0
                or notes_gate.get("input_mode")!="synthetic_derived_fixture"
                or notes_gate.get("archived_capture_replayed") is not False or notes_gate.get("input_fixture")!=notes_fixture):
            raise RuntimeError("Notes TaskInfo gate requires the exact bundled synthetic input and v2 provenance")
        if (notes_gate.get("inputs_before")!=notes_gate.get("inputs_after")
                or type(notes_gate.get("inputs_before")) is not list or notes_fixture not in notes_gate["inputs_before"]
                or not any(row["path"]=="tests/notes-task-info-reader/synthetic-notes-census.json"
                    and row["sha256"]==notes_fixture["sha256"] for row in report["source_inputs"])):
            raise RuntimeError("Notes synthetic fixture is missing from complete fixed before/after inputs")
        notes_cases=notes_gate.get("reflection_cases",{})
        if (notes_cases.get("schema")!="hepta.notes-task-info-reader-host.v2" or notes_cases.get("all_pass") is not True
                or notes_cases.get("input_mode")!="synthetic_derived_fixture"
                or notes_cases.get("input_sha256")!=notes_fixture["sha256"]
                or notes_cases.get("archived_capture_replayed") is not False
                or "actual_capture_sha256" not in notes_cases or notes_cases["actual_capture_sha256"] is not None
                or notes_cases.get("input_values_rehydrated") is not True
                or notes_cases.get("synthetic_binder_tokens") is not True
                or notes_cases.get("framework_and_clock_fixtures_synthetic") is not True
                or notes_cases.get("complete_production_reflection_adapters") is not True
                or notes_cases.get("hardware_qualification_claimed") is not False
                or any(type(notes_cases.get(k)) is not int or notes_cases[k]!=0
                    for k in ("phone_operations","get_child_tasks_calls","mutation_calls"))
                or type(notes_cases.get("cases")) is not int or notes_cases["cases"]!=71
                or type(notes_cases.get("assertions")) is not int or notes_cases["assertions"]!=238):
            raise RuntimeError("Notes TaskInfo case receipt or original 71 cases and bounded-sampling assertion contract differs")
        notes_names=notes_cases.get("case_names")
        if (type(notes_names) is not list or len(notes_names)!=71
                or any(type(name) is not str or not name for name in notes_names) or len(set(notes_names))!=71):
            raise RuntimeError("Notes TaskInfo case names are incomplete or duplicated")
        notes_empty=notes_cases.get("empty_activity",{})
        if (notes_empty.get("schema")!="hepta.notes-empty-activity-host.v1" or notes_empty.get("all_pass") is not True
                or type(notes_empty.get("cases")) is not int or notes_empty["cases"]!=14
                or type(notes_empty.get("assertions")) is not int or notes_empty["assertions"]!=59
                or type(notes_empty.get("case_names")) is not list or len(notes_empty["case_names"])!=14
                or any(type(name) is not str or not name for name in notes_empty["case_names"])
                or len(set(notes_empty["case_names"]))!=14
                or notes_empty.get("framework_and_binder_fixtures_synthetic") is not True
                or type(notes_empty.get("phone_operations")) is not int or notes_empty["phone_operations"]!=0):
            raise RuntimeError("Notes empty-activity and actual-field diagnostic cases differ")
        first_root=notes_cases.get("first_root_bootstrap",{})
        if (first_root.get("cases")!=22 or first_root.get("assertions")!=116
                or len(set(first_root.get("case_names",[])))!=22 or first_root.get("phone_operations")!=0
                or first_root.get("framework_and_binder_fixtures_synthetic") is not True):
            raise RuntimeError("Complete bound first-root read and refusal cases required")
        notes_stability=notes_cases.get("taskinfo_stability",{})
        if (notes_stability.get("schema")!="hepta.notes-taskinfo-stability-host.v1" or notes_stability.get("all_pass") is not True
                or type(notes_stability.get("cases")) is not int or notes_stability["cases"]!=12
                or type(notes_stability.get("assertions")) is not int or notes_stability["assertions"]!=60
                or type(notes_stability.get("case_names")) is not list or len(notes_stability["case_names"])!=12
                or any(type(name) is not str or not name for name in notes_stability["case_names"])
                or len(set(notes_stability["case_names"]))!=12
                or notes_stability.get("framework_and_binder_fixtures_synthetic") is not True
                or type(notes_stability.get("phone_operations")) is not int or notes_stability["phone_operations"]!=0
                or type(notes_stability.get("intent_redispatches")) is not int or notes_stability["intent_redispatches"]!=0
                or notes_stability.get("maximum_complete_samples")!=3 or notes_stability.get("maximum_frame_ms")!=1500):
            raise RuntimeError("Notes bounded read-only stability and immutable identity cases differ")
        notes_private=notes_gate.get("original_private_cases",{})
        if (notes_private.get("schema")!="hepta.profile-broker-host-tests.v1" or notes_private.get("passed") is not True
                or type(notes_private.get("cases")) is not int or notes_private["cases"]!=47
                or type(notes_private.get("assertions")) is not int or notes_private["assertions"]!=449
                or notes_private.get("framework_fixtures_synthetic") is not True or notes_private.get("phone_contacted") is not False):
            raise RuntimeError("Notes gate changed the original private 47/449 contract")
        notes_stages=notes_gate.get("stages")
        if (type(notes_stages) is not list or [row.get("name") for row in notes_stages]!=
                ["compile-reflection","reflection-cases","compile-original-private","original-private-cases"]
                or any(type(row.get("exit_code")) is not int or row["exit_code"]!=0 for row in notes_stages)):
            raise RuntimeError("Notes gate lacks its four actual compile/run stages")
        report["notes_task_info_reader_gate"]={"bytes":len(notes_raw),
            "sha256":hashlib.sha256(notes_raw).hexdigest(),"input_fixture":notes_fixture,
            "cases":notes_cases,"original_private_cases":notes_private}
        run("personal-notes-absence",[sys.executable,"-B",ROOT/"tests/personal-notes-absence/run_host.py",
            "--source",ROOT,"--output",out/"personal-notes-absence","--java-home",java_home,"--json-jar",json_jar])
        notes_absence_raw=(out/"personal-notes-absence/RESULT.json").read_bytes()
        notes_absence=json.loads(notes_absence_raw)
        if (notes_absence.get("schema")!="hepta.personal-notes-absence-host-validation.v1"
                or notes_absence.get("all_pass") is not True or notes_absence.get("strict_release8") is not True
                or notes_absence.get("inputs_unchanged") is not True
                or notes_absence.get("all_task_values_synthetic") is not True
                or notes_absence.get("framework_samples_synthetic") is not True
                or notes_absence.get("current_installation_pm_fixture_synthetic") is not True
                or notes_absence.get("owned_process_factory_replacements_only") is not True
                or notes_absence.get("android_runtime") is not False
                or notes_absence.get("business_success_claimed") is not False
                or type(notes_absence.get("phone_operations")) is not int or notes_absence["phone_operations"]!=0
                or notes_absence.get("json_jar_sha256")!="3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed"):
            raise RuntimeError("Notes absence requires strict Java 8 compilation and unchanged synthetic host provenance")
        notes_absence_contracts={
            "policy":("hepta.personal-notes-absence-host.v1","cases",91,109,"case_names",
                "945275de9519682a14a8fbda5b914bb8098349bcb66b854d924ea713d75d9560"),
            "client":("hepta.personal-notes-recovery-client-host-tests.v1","checks",27,247,"cases",
                "a3bc86072c411a9ed2cd791ce832e690812b6fc333248be4ac0e1af823188c9a"),
            "post-model":("hepta.personal-notes-post-model-host.v1","cases",51,89,"case_names",
                "6069172caafbc3746974a84016abc18409b16ccd4cb9635dc5c90f5ea7a3ddb9")}
        for key,(schema,metric,count,assertions,names_metric,names_hash) in notes_absence_contracts.items():
            cases=notes_absence.get(key,{})
            if (cases.get("schema")!=schema or cases.get("all_pass",cases.get("passed")) is not True
                    or type(cases.get(metric)) is not int or cases[metric]!=count
                    or type(cases.get("assertions")) is not int or cases["assertions"]!=assertions):
                raise RuntimeError("Notes absence case contract changed: "+key)
            names=cases.get(names_metric)
            if (type(names) is not list or len(names)!=count or len(set(names))!=count
                    or any(type(name) is not str or not name for name in names)
                    or hashlib.sha256(json.dumps(names,ensure_ascii=True,separators=(",",":")).encode()).hexdigest()!=names_hash):
                raise RuntimeError("Notes absence case identities changed: "+key)
            original=json.loads((out/"personal-notes-absence"/(key+".stdout")).read_bytes())
            if original!=cases:
                raise RuntimeError("Notes absence aggregate differs from actual Java stdout: "+key)
        census=notes_absence.get("display-census")
        if (type(census) is not dict or type(census.get("cases")) is not int or census["cases"]!=15
                or type(census.get("assertions")) is not int or census["assertions"]!=16
                or census.get("failed")!=[]
                or type(census.get("phone_operations")) is not int or census["phone_operations"]!=0):
            raise RuntimeError("Notes display census case contract changed")
        census_names=census.get("passed")
        if (type(census_names) is not list or len(census_names)!=15 or len(set(census_names))!=15
                or any(type(name) is not str or not name for name in census_names)
                or hashlib.sha256(json.dumps(census_names,ensure_ascii=True,separators=(",",":")).encode()).hexdigest()!="950c6a97ac544edd3d18116a03a42612aff33ed110c17ab85fa359e6cfaf4a90"):
            raise RuntimeError("Notes display census case identities changed")
        if json.loads((out/"personal-notes-absence/display-census.stdout").read_bytes())!=census:
            raise RuntimeError("Notes display census aggregate differs from actual Java stdout")
        notes_absence_stages=notes_absence.get("stages")
        if (type(notes_absence_stages) is not list or [row.get("stage") for row in notes_absence_stages]!=
                ["policy-compile","policy","display-census","client-compile","client","post-model"]
                or any(type(row.get("exit_code")) is not int or row["exit_code"]!=0 for row in notes_absence_stages)):
            raise RuntimeError("Notes absence lacks all six real compile/run stages")
        report["personal_notes_absence_gate"]={"bytes":len(notes_absence_raw),
            "sha256":hashlib.sha256(notes_absence_raw).hexdigest(),
            "policy":notes_absence["policy"],"display-census":census,"client":notes_absence["client"],"post-model":notes_absence["post-model"]}
        run("native-auto-target",[sys.executable,"-B",ROOT/"tests/native-auto-target/run_host.py",
            "--source",ROOT,"--output",out/"native-auto-target","--java-home",java_home,"--json-jar",json_jar])
        run("ui-memory-feedback",[sys.executable,"-B",ROOT/"tests/ui-memory-feedback/run_host.py",
            "--source",ROOT,"--output",out/"ui-memory-feedback","--java-home",java_home,"--json-jar",json_jar])
        run("native-xiaomi-budget-preview",[sys.executable,"-B",ROOT/"tests/native-xiaomi-budget-preview/run_host.py",
            "--source",ROOT,"--output",out/"native-xiaomi-budget-preview","--java-home",java_home,"--json-jar",json_jar])
        run("native-search-login-handoff",[sys.executable,"-B",ROOT/"tests/native-search-session/run_host.py",
            "--source",ROOT,"--output",out/"native-search-login-handoff","--java-home",java_home,"--json-jar",json_jar])
        run("native-search-producer",[sys.executable,"-B",ROOT/"tests/native-search-producer/run_producer.py",
            "--source",ROOT,"--output",out/"native-search-producer","--java-home",java_home,"--json-jar",json_jar])
        run("native-search-post-d-getter",[sys.executable,"-B",ROOT/"tests/native-search-post-d-getter/run_focused.py",
            "--source",ROOT,"--output",out/"native-search-post-d-getter","--java-home",java_home,"--json-jar",json_jar])
        getter_raw=(out/"native-search-post-d-getter/RESULT.json").read_bytes()
        getter=json.loads(getter_raw)
        if (getter.get("schema")!="hepta.native-search-post-D-getter-host.v1" or getter.get("all_pass") is not True
                or getter.get("strict_release8") is not True or getter.get("actual_producer_executed") is not True
                or getter.get("all_inputs_unchanged") is not True or getter.get("generated_whole_inverse") is not True
                or getter.get("case_count")!=27 or getter.get("phone_operations")!=0 or getter.get("actual_model_calls")!=0
                or getter.get("business_verified") is not False or getter.get("original_replay") is not False
                or getter.get("original_device_run_remains_failed") is not True):
            raise RuntimeError("post-D getter gate must exercise actual producer without claiming device/model success")
        getter_suites=getter.get("suites")
        if (type(getter_suites) is not list or len(getter_suites)!=2
                or [(x.get("case_count"),x.get("case_names_sha256")) for x in getter_suites]!=[
                    (12,"4c91284c9bc4f562ebfb006e8cccce32d9e73c5b3b809ba812f1ce54d508aa0a"),
                    (15,"c3fec4ea7459c33021aa56058f033d26d682cf20d9128fa682885720e89eeb24")]):
            raise RuntimeError("complete fixed getter/release and actual-controller case sets required")
        getter_outer={row["path"]:row for row in report["source_inputs"]}
        if not getter.get("source_inputs"):
            raise RuntimeError("getter gate source bindings missing")
        for row in getter["source_inputs"]:
            relative=str(Path(row["path"]).resolve().relative_to(ROOT))
            outer=getter_outer.get(relative)
            member_bytes=(ROOT/relative).read_bytes()
            if (outer is None or outer["sha256"]!=row["sha256"] or len(member_bytes)!=row["bytes"]
                    or hashlib.sha256(member_bytes).hexdigest()!=row["sha256"]):
                raise RuntimeError("getter gate source lacks matching complete outer provenance: "+relative)
        report["native_search_post_d_getter"]={"path":"native-search-post-d-getter/RESULT.json","bytes":len(getter_raw),
            "sha256":hashlib.sha256(getter_raw).hexdigest(),"cases":27,"phone_operations":0,"actual_model_calls":0}

        census_source=ROOT/"src/org/trillionnium/hepta/background/ProfileRecoveryProcesses.java"
        run("profile-recovery-census",[sys.executable,"-B",ROOT/"tests/profile-recovery-census/run_host.py",
            "--source-root",ROOT,"--expected-processes",hashlib.sha256(census_source.read_bytes()).hexdigest(),
            "--jdk-bin",java_home/"bin","--json-jar",json_jar,"--output",out/"profile-recovery-census"])
        run("foreground-concurrency",[sys.executable,"-B",ROOT/"tests/public-profile-history/run_concurrency_host.py",
            "--source",ROOT,"--output",out/"foreground-concurrency","--java-home",java_home,"--json-jar",json_jar])
        concurrency_raw=(out/"foreground-concurrency/RESULT.json").read_bytes()
        concurrency=json.loads(concurrency_raw)
        if (concurrency.get("schema")!="hepta.foreground-concurrency-host.v1"
                or concurrency.get("all_pass") is not True or concurrency.get("strict_release8") is not True
                or concurrency.get("source_inputs_unchanged") is not True or concurrency.get("json_jar_unchanged") is not True
                or concurrency.get("framework_and_user_activity_synthetic") is not True
                or concurrency.get("actual_production_custody_and_receipt_readers") is not True
                or concurrency.get("android_runtime") is not False or concurrency.get("native_model_executed") is not False
                or type(concurrency.get("phone_operations")) is not int or concurrency["phone_operations"]!=0):
            raise RuntimeError("Foreground concurrency host receipt differs")
        concurrency_contracts={
            "custody":(23,44,"1634b5644fbb6accc3c4e9dce37d6c10203fa9954d0b0cbe26079c256c1fcdc6"),
            "receipts":(25,30,"c503a5913d9899568542aa784d996a8822fc25302eee3b962d6d5730477fbe8b"),
            "recovery_entry":(6,8,"02d4d12aead56f784df256a64a920dce313d364ee0edcf71e54aeb6023384fa0")}
        if set(concurrency.get("cases",{}))!=set(concurrency_contracts):
            raise RuntimeError("Foreground concurrency case groups differ")
        for name,(count,assertions,names_sha) in concurrency_contracts.items():
            cases=concurrency["cases"][name]
            names=cases.get("case_names")
            if (cases.get("passed") is not True or type(cases.get("cases")) is not int or cases["cases"]!=count
                    or type(cases.get("assertions")) is not int or cases["assertions"]!=assertions
                    or type(names) is not list or len(names)!=count or len(set(names))!=count
                    or cases.get("case_names_sha256")!=names_sha
                    or hashlib.sha256(json.dumps(names,ensure_ascii=False,separators=(",",":")).encode()).hexdigest()!=names_sha):
                raise RuntimeError("Foreground concurrency case contract differs: "+name)
        if ([row.get("name") for row in concurrency.get("stages",[])]!=["compile","custody","receipts","recovery_entry"]
                or any(row.get("exit_code")!=0 for row in concurrency["stages"])):
            raise RuntimeError("Foreground concurrency compile/run stages incomplete")
        report["foreground_concurrency_gate"]={"bytes":len(concurrency_raw),
            "sha256":hashlib.sha256(concurrency_raw).hexdigest(),"cases":concurrency["cases"]}
        run("ctrip-form-observation",[sys.executable,"-B",ROOT/"tests/native-ctrip-form-observation/run_host.py",
            "--source",ROOT,"--output",out/"ctrip-form-observation","--java-home",java_home,"--json-jar",json_jar])
        run("native-search-final-target-census",[sys.executable,"-B",ROOT/"tests/native-search-final-target-census/run_host.py",
            "--source",ROOT,"--output",out/"native-search-final-target-census","--java-home",java_home,"--json-jar",json_jar])
        run("ctrip-home-observation",[sys.executable,"-B",ROOT/"tests/native-ctrip-home-observation/run_all_host.py",
            "--source",ROOT,"--output",out/"ctrip-home-observation","--java-home",java_home,"--json-jar",json_jar])
        run("xiaomi-home-observation",[sys.executable,"-B",ROOT/"tests/native-xiaomi-home-observation/run_all_host.py",
            "--source",ROOT,"--output",out/"xiaomi-home-observation","--java-home",java_home,"--json-jar",json_jar])
        run("native-form-history-actions",[sys.executable,"-B",ROOT/"tests/native-form-history-actions/run_host.py",
            "--source",ROOT,"--output",out/"native-form-history-actions","--java-home",java_home])
        run("ctrip-startup-promotion",[sys.executable,"-B",ROOT/"tests/native-ctrip-promotion/run_host.py",
            "--out",out/"ctrip-startup-promotion","--java-home",java_home,"--json-jar",json_jar])
        run("ctrip-login-return-calendar-minimum",[sys.executable,"-B",ROOT/"tests/native-ctrip-login-form-terminal/run_host.py",
            "--source",ROOT,"--output",out/"ctrip-login-return-calendar-minimum","--java-home",java_home,"--json-jar",json_jar])
        run("native-calendar-projection",[sys.executable,"-B",ROOT/"tests/native-calendar-projection/run_host.py",
            "--source",ROOT,"--output",out/"native-calendar-projection","--java-home",java_home,"--json-jar",json_jar])
        run("ctrip-sibling-calendar",[sys.executable,"-B",ROOT/"tests/native-calendar-sibling/run_host.py",
            "--source",ROOT,"--output",out/"ctrip-sibling-calendar","--java-home",java_home,"--json-jar",json_jar])
        run("public-profile-terminal-bridge",[sys.executable,"-B",ROOT/"tests/public-profile-terminal-bridge/run_host.py",
            "--source",ROOT,"--output",out/"public-profile-terminal-bridge","--java-home",java_home,"--json-jar",json_jar])
        bridge_raw=(out/"public-profile-terminal-bridge/RESULT.json").read_bytes()
        bridge=json.loads(bridge_raw)
        if (bridge.get("schema")!="hepta.public-profile-terminal-bridge-host.v1" or bridge.get("all_pass") is not True
                or bridge.get("strict_release8") is not True or bridge.get("source_inputs_unchanged") is not True
                or bridge.get("tools_unchanged") is not True or bridge.get("android_runtime") is not False
                or bridge.get("native_model_executed") is not False or bridge.get("full_android_controller_compiled_or_executed") is not False
                or bridge.get("controller_bridge_verbatim_extraction") is not True
                or bridge.get("actual_profile_owned_task_producer") is not True or bridge.get("actual_background_session_consumer") is not True
                or bridge.get("actual_native_session_terminal") is not True or bridge.get("framework_model_installed_and_worker_io_synthetic") is not True
                or type(bridge.get("phone_operations")) is not int or bridge["phone_operations"]!=0):
            raise RuntimeError("Public profile terminal bridge receipt differs")
        bridge_contracts={'legacy': (1, 28, 'ad7777f8f55f49c6fdf31b255460e7526ce4449eaec94a2378ce3e7f6ebdf864', 0, 1), 'candidate': (33, 412, '5f2b560320c45a07a342a67ef1e8e703b2cf390494ca1406ebe549814322312d', 11, 17), 'normal_phase': (15, 166, 'ac8d0bc5fccbf7cd7b9a7d39cb6c565d54e8942dd2e15943a72c265fd8a83465', 1, 4)}
        if set(bridge.get("cases",{}))!=set(bridge_contracts):
            raise RuntimeError("Public profile terminal bridge case groups differ")
        bridge_summary={}
        for name,(count,assertions,names_sha,refusals,terminals) in bridge_contracts.items():
            cases=bridge["cases"][name];names=cases.get("case_names")
            if (cases.get("schema")!="hepta.public-profile-terminal-bridge-cases.v1" or cases.get("all_pass") is not True
                    or type(cases.get("cases")) is not int or cases["cases"]!=count
                    or type(cases.get("assertions")) is not int or cases["assertions"]!=assertions
                    or type(names) is not list or len(names)!=count or len(set(names))!=count
                    or cases.get("case_names_sha256")!=names_sha
                    or hashlib.sha256(json.dumps(names,ensure_ascii=False,separators=(",",":")).encode()).hexdigest()!=names_sha
                    or type(cases.get("real_nested_consumer_refusals")) is not int or cases["real_nested_consumer_refusals"]!=refusals
                    or type(cases.get("full_native_terminal_calls")) is not int or cases["full_native_terminal_calls"]!=terminals
                    or cases.get("old_bridge_full_terminal_reproduced") is not (name=="legacy")):
                raise RuntimeError("Public profile terminal bridge exact case contract differs: "+name)
            actual=json.loads((out/"public-profile-terminal-bridge"/(name+"-CASES.json")).read_bytes())
            aggregate=dict(cases);aggregate.pop("case_names_sha256")
            lines=(out/"public-profile-terminal-bridge"/(name+".stdout")).read_text().splitlines()
            emitted=[line for line in lines if line.startswith("{")]
            if (aggregate!=actual or len(emitted)!=1 or json.loads(emitted[0])!=actual
                    or [line[5:] for line in lines if line.startswith("PASS ")]!=names):
                raise RuntimeError("Public profile terminal bridge cases differ from actual Java output: "+name)
            bridge_summary[name]={key:cases[key] for key in ("cases","assertions","case_names_sha256",
                "real_nested_consumer_refusals","full_native_terminal_calls","old_bridge_full_terminal_reproduced")}
        if ([row.get("name") for row in bridge.get("stages",[])]!=["compile","legacy","candidate","normal_phase"]
                or any(type(row.get("exit_code")) is not int or row["exit_code"]!=0 for row in bridge["stages"])
                or bridge.get("controller_bridge",{}).get("verbatim_method_and_helpers") is not True
                or bridge["controller_bridge"].get("source",{}).get("sha256")!=hashlib.sha256((ROOT/"src/org/trillionnium/hepta/local/LocalTaskController.java").read_bytes()).hexdigest()):
            raise RuntimeError("Public profile terminal bridge actual source or compile/run stages differ")
        report["public_profile_terminal_bridge_gate"]={"bytes":len(bridge_raw),
            "sha256":hashlib.sha256(bridge_raw).hexdigest(),"cases":bridge_summary}
        run("owned-worker-cancellation",[sys.executable,"-B",ROOT/"tests/owned-worker-cancellation/run_host_tests.py",
            "--source",ROOT,"--output",out/"owned-worker-cancellation"])
        run("background-owned-task-policy",[sys.executable,"-B",ROOT/"tests/background-owned-task/run_host_tests.py",
            "--out",out/"background-owned-task-policy","--java",java])
        run("sdk-exception-failure-audit",[sys.executable,"-B",ROOT/"tests/sdk-exception-failure-audit/run_host.py",
            "--source",ROOT,"--output",out/"sdk-exception-failure-audit","--java-home",java_home,
            "--json-jar",json_jar,"--python",Path(sys.executable).resolve()])
        run("owned-generation-cleanup",[sys.executable,"-B",ROOT/"tests/owned-generation-cleanup/run_host.py",
            "--source",ROOT,"--output",out/"owned-generation-cleanup","--java-home",java_home,
            "--json-jar",json_jar,"--python",Path(sys.executable).resolve(),"--cc",Path(cc).resolve()])
        additional_contracts={"owned-generation-cleanup":{"schema":"hepta.owned-generation-cleanup-gate.v1","case_schema":"hepta.owned-generation-cleanup-host.v1","cases":87,"metric":"checks","count":267,"case_names_sha256":"2f63e71ea898341d5818b437c2977d8eb9023c207484a0a6587f73b23239180f"},"sdk-exception-failure-audit":{"schema":"hepta.sdk-exception-failure-audit-gate.v1","case_schema":"hepta.sdk-exception-failure-audit-host.v1","cases":47,"metric":"assertions","count":116,"case_names_sha256":"a3120f7619f8358d591dad3dc7a6a71f80c0946a1567a02ceac39b724ab341b5"}}
        report["mandatory_additional_gate_receipts"]={}
        for name in ("sdk-exception-failure-audit","owned-generation-cleanup"):
            contract=additional_contracts[name]
            gate_path=out/name/"RESULT.json"
            gate_raw=gate_path.read_bytes()
            gate=json.loads(gate_raw)
            if gate.get("schema")!=contract["schema"] or gate.get("all_pass") is not True or gate.get("inputs_unchanged") is not True:
                raise RuntimeError("Mandatory additional gate lacks its successful unchanged-input receipt: "+name)
            cases=gate.get("cases")
            if type(cases) is not dict or cases.get("schema")!=contract["case_schema"] or cases.get("all_pass") is not True:
                raise RuntimeError("Mandatory additional gate has no typed case receipt: "+name)
            if type(cases.get("cases")) is not int or cases["cases"]!=contract["cases"] or type(cases.get(contract["metric"])) is not int or cases[contract["metric"]]!=contract["count"]:
                raise RuntimeError("Mandatory additional gate has incomplete cases/assertions: "+name)
            names=cases.get("case_names")
            if type(names) is not list or any(type(x) is not str for x in names) or len(names)!=contract["cases"] or len(set(names))!=len(names):
                raise RuntimeError("Mandatory additional gate case identities are missing or duplicated: "+name)
            names_hash=hashlib.sha256(json.dumps(names,ensure_ascii=True,separators=(",",":")).encode()).hexdigest()
            if names_hash!=contract["case_names_sha256"]:
                raise RuntimeError("Mandatory additional gate case identities changed: "+name)
            cases_original=json.loads((out/name/"CASES.json").read_bytes())
            if json.dumps(cases_original,sort_keys=True,separators=(",",":"))!=json.dumps(cases,sort_keys=True,separators=(",",":")):
                raise RuntimeError("Mandatory additional gate RESULT/CASES originals differ: "+name)
            report["mandatory_additional_gate_receipts"][name]={
                "path":str(gate_path),"bytes":len(gate_raw),"sha256":hashlib.sha256(gate_raw).hexdigest(),
                "schema":gate["schema"],"cases":cases}
        run("profile-permission-transient",[sys.executable,"-B",ROOT/"tests/profile-permission-transient/run_host.py",
            "--source",ROOT,"--output",out/"profile-permission-transient","--java-home",java_home])
        permission_raw=(out/"profile-permission-transient/RESULT.json").read_bytes()
        permission_gate=json.loads(permission_raw)
        permission_cases=permission_gate.get("synthetic_summary",{})
        if (permission_gate.get("schema")!="hepta.profile-permission-transient-canonical-host.v1"
                or permission_gate.get("all_pass") is not True or permission_gate.get("source_inputs_unchanged") is not True
                or permission_gate.get("real_dump_requested") is not False
                or permission_cases.get("passed") is not True or permission_cases.get("cases")!=16
                or permission_cases.get("fixture_kind")!="synthetic"):
            raise RuntimeError("Mandatory permission transient gate receipt differs")
        report["permission_transient_gate"]={"bytes":len(permission_raw),
            "sha256":hashlib.sha256(permission_raw).hexdigest(),"cases":permission_cases}
        # The new preparation route does not change any ordinary ownership gate.
        # Execute its core and actual worker separately; Android IO remains explicit.
        permission_contracts={
            "profile-permission-initialization":("hepta.permission-init-core-host.v1",{
                "new_policy_cases":(81,330),"physical_fence_cases":(26,40)}),
            "profile-permission-ui":("hepta.permission-ui-host.v1",{"checks":(23,104),"late_ready_broker":(11,22)})}
        report["permission_initialization_gates"]={}
        for name,(schema,case_contracts) in permission_contracts.items():
            run(name,[sys.executable,"-B",ROOT/"tests"/name/"run_host.py",
                "--source",ROOT,"--output",out/name,"--java-home",java_home]
                +(["--json-jar",json_jar] if name=="profile-permission-ui" else []))
            receipt_raw=(out/name/"RESULT.json").read_bytes()
            receipt=json.loads(receipt_raw)
            if (receipt.get("schema")!=schema or receipt.get("all_pass") is not True
                    or receipt.get("source_inputs_unchanged") is not True
                    or receipt.get("java_release_api_check") is not True
                    or receipt.get("phone_contacted") is not False
                    or receipt.get("android_adapters_compiled") is not False):
                raise RuntimeError("Permission initialization gate receipt differs: "+name)
            for key,(cases,assertions) in case_contracts.items():
                actual=receipt.get(key,{})
                if (actual.get("all_pass") is not True or type(actual.get("cases")) is not int
                        or actual["cases"]!=cases or type(actual.get("assertions")) is not int
                        or actual["assertions"]!=assertions or actual.get("android_adapter_executed") is not False
                        or actual.get("phone_contacted") is not False):
                    raise RuntimeError("Permission initialization cases differ: "+name+"/"+key)
            report["permission_initialization_gates"][name]={"bytes":len(receipt_raw),
                "sha256":hashlib.sha256(receipt_raw).hexdigest(),
                "cases":{key:receipt[key] for key in case_contracts}}
        run("visual-prompt-projection",[sys.executable,"-B",ROOT/"tests/visual-prompt-projection/run_host_tests.py",
            "--source",ROOT,"--out",out/"visual-prompt-projection","--json-jar",json_jar,"--release8"])
        run("vlm-result-contract",[sys.executable,"-B",ROOT/"tests/vlm-contract/run_host_tests.py",
            "--source",ROOT,"--output",out/"vlm-result-contract","--java-home",java_home])
        run("vlm-template-render",[sys.executable,"-B",ROOT/"tests/vlm-contract/check_template.py",
            "--template",ROOT/"tests/vlm-contract/fixtures/gui-owl-chat-template.jinja",
            "--output",out/"vlm-template-render"])
        run("vlm-runtime-pin-hardlinks",[sys.executable,"-B",ROOT/"native/vlm-worker/tools/test_runtime_pins.py",
            "--out",out/"vlm-runtime-pin-hardlinks","--require-runtime-io"])
        runtime_pin_raw=(out/"vlm-runtime-pin-hardlinks/RESULT.json").read_bytes()
        runtime_pin_gate=json.loads(runtime_pin_raw)
        runtime_pin_cases=runtime_pin_gate.get("result",{})
        if (runtime_pin_gate.get("schema")!="hepta.vlm.runtime-pin-host-run.v1"
                or runtime_pin_gate.get("passed") is not True
                or runtime_pin_gate.get("metadata_policy_is_struct_replay") is not True
                or runtime_pin_gate.get("runtime_file_io_is_actual_os") is not True
                or runtime_pin_gate.get("actual_phone_metadata_replayed") is not False
                or runtime_pin_gate.get("phone_contacted") is not False
                or runtime_pin_gate.get("model_inference_performed") is not False
                or runtime_pin_cases.get("schema")!="hepta.vlm.runtime-pin-host.v1"
                or runtime_pin_cases.get("passed") is not True
                or runtime_pin_cases.get("policy_cases")!=17 or runtime_pin_cases.get("io_cases")!=12
                or runtime_pin_cases.get("checks")!=82
                or runtime_pin_cases.get("runtime_real_file_io_verified") is not True
                or runtime_pin_cases.get("host_uid")!=1000 or runtime_pin_cases.get("host_gid")!=1000
                or runtime_pin_cases.get("phone_contacted") is not False
                or runtime_pin_cases.get("model_inference_performed") is not False):
            raise RuntimeError("Runtime-only hardlink pin policy or actual OS IO cases differ")
        if json.loads((out/"vlm-runtime-pin-hardlinks/run.stdout").read_bytes())!=runtime_pin_cases:
            raise RuntimeError("Runtime pin cases differ from actual C stdout")
        runtime_pin_inputs=runtime_pin_gate.get("source_inputs")
        if type(runtime_pin_inputs) is not list or not runtime_pin_inputs:
            raise RuntimeError("Runtime pin producer inputs missing")
        runtime_pin_paths=set()
        for item in runtime_pin_inputs:
            path=Path(item["path"])
            if (not path.is_absolute() or path.is_symlink() or str(path) in runtime_pin_paths
                    or ROOT/"native/vlm-worker" not in path.parents):
                raise RuntimeError("Runtime pin input is aliased, duplicate or outside its fixed source")
            runtime_pin_paths.add(str(path));data=path.read_bytes()
            if len(data)!=item["bytes"] or hashlib.sha256(data).hexdigest()!=item["sha256"]:
                raise RuntimeError("Runtime pin input changed during its gate")
        report["vlm_runtime_pin_hardlinks_gate"]={"bytes":len(runtime_pin_raw),
            "sha256":hashlib.sha256(runtime_pin_raw).hexdigest(),"cases":runtime_pin_cases,
            "phone_contacted":False,"model_inference_performed":False}
        run("vlm-adapter-lifecycle",[sys.executable,"-B",ROOT/"tests/vlm-adapter/run_host.py",
            "--source",ROOT,"--output",out/"vlm-adapter-lifecycle","--java-home",java_home,
            "--json-jar",json_jar,"--template",ROOT/"tests/vlm-contract/fixtures/gui-owl-chat-template.jinja"])
        run("mobi047-adapter-lifecycle",[sys.executable,"-B",ROOT/"tests/mobi047/run_adapter_host.py",
            "--source",ROOT,"--output",out/"mobi047-adapter-lifecycle","--java-home",java_home,"--json-jar",json_jar])
        mobi_adapter_raw=(out/"mobi047-adapter-lifecycle/RESULT.json").read_bytes()
        mobi_adapter=json.loads(mobi_adapter_raw)
        if (mobi_adapter.get("schema")!="hepta.mobi047.adapter-host.v1" or mobi_adapter.get("all_pass") is not True
                or mobi_adapter.get("strict_release8") is not True or mobi_adapter.get("lint")!="-Xlint:all"
                or mobi_adapter.get("supplemental_serial_lint_boundary") is not False
                or mobi_adapter.get("actual_adapter_executed") is not True or mobi_adapter.get("exact_engine_lease_members") is not True
                or mobi_adapter.get("source_inputs_unchanged") is not True or mobi_adapter.get("case_count")!=12
                or mobi_adapter.get("assertions")!=44
                or mobi_adapter.get("case_names_sha256")!="cbba54a6fb9cf4db31eab93321c1532fea76c562ca95121a513bb8c0673b8508"
                or mobi_adapter.get("phone_operations")!=0 or mobi_adapter.get("native_model_executed") is not False
                or mobi_adapter.get("native_process_launched") is not False or mobi_adapter.get("android_runtime") is not False
                or mobi_adapter.get("kernel_generation_absence_proven") is not False):
            raise RuntimeError("Mobi047 lifecycle gate must execute exact original lease cases with honest host-only boundaries")
        report["mobi047_adapter_gate"]={"path":"mobi047-adapter-lifecycle/RESULT.json","bytes":len(mobi_adapter_raw),
            "sha256":hashlib.sha256(mobi_adapter_raw).hexdigest(),"cases":12,"assertions":44,"strict_release8":True,
            "phone_operations":0,"native_model_executed":False,"native_process_launched":False}
        run("mobi047-installed-assets",[sys.executable,"-B",ROOT/"tests/mobi047-installed-assets/run_host.py",
            "--source",ROOT,"--output",out/"mobi047-installed-assets","--java-home",java_home])
        installed_raw=(out/"mobi047-installed-assets/RESULT.json").read_bytes()
        installed=json.loads(installed_raw)
        if (installed.get("schema")!="hepta.mobi047.installed-assets-host.v1" or installed.get("passed") is not True
                or installed.get("baseline_reconstructed_sha256")!="ac9f4ebe24331bd415aa7becebecc9deb144177751aa039c234eb4451333373e"
                or installed.get("baseline_external_source_required") is not False
                or installed.get("recorded_actual_metadata_vectors")!=11 or installed.get("metadata_cases")!=29
                or installed.get("synthetic_metadata_cases")!=18 or installed.get("old_java_checks")!=40
                or installed.get("new_java_checks")!=40 or installed.get("native_checks")!=29
                or installed.get("unchanged_hash_reader_and_identity_verifier") is not True
                or installed.get("sources_unchanged") is not True
                or installed.get("native_and_java_metadata_exactly_agree") is not True
                or installed.get("actual_metadata_tested") is not True
                or installed.get("actual_io")!="recorded metadata via explicit synthetic Os.lstat ports"
                or installed.get("actual_original_capture_replayed") is not None
                or installed.get("phone_operations")!=0 or installed.get("model_inference_tested") is not False):
            raise RuntimeError("Installed runtime metadata gate must preserve private model, SHA and identity checks")
        installed_expected={str(ROOT/p) for p in (
            "src/org/trillionnium/hepta/local/Mobi047InferenceAdapter.java",
            "src/org/trillionnium/hepta/local/Mobi047Pins.java",
            "native/vlm-worker/native/generation-bridge.c",
            "tests/mobi047-installed-assets/run_host.py",
            "tests/mobi047-installed-assets/actual-native-metadata.json",
            "tests/mobi047-control-pipe/DERIVATION.json",
            "tests/native-mobi-task-deadline/source-splices.json",
            "tools/mobi047_prefill512_source.py",
            "native/runtime-candidates/mobi047/prefill512-source-splices.json",
            "tools/mobi047_checkpoint0_source.py","tools/mobi047_checkpoint0_source.json")}
        installed_inputs=installed.get("source_inputs",[])
        if len(installed_inputs)!=11 or {row.get("path") for row in installed_inputs}!=installed_expected:
            raise RuntimeError("Installed runtime metadata gate source closure differs")
        outer_inputs={row["path"]:row["sha256"] for row in report["source_inputs"]}
        for row in installed_inputs:
            p=Path(row["path"])
            if p.is_symlink() or p.resolve()!=p:raise RuntimeError("Installed runtime metadata gate input is aliased")
            raw=p.read_bytes();relative=str(p.relative_to(ROOT))
            if len(raw)!=row["bytes"] or hashlib.sha256(raw).hexdigest()!=row["sha256"] or outer_inputs.get(relative)!=row["sha256"]:
                raise RuntimeError("Installed runtime metadata gate input differs from outer source closure")
        installed_commands=installed.get("commands",[])
        if [row.get("name") for row in installed_commands]!=["javac","baseline","candidate","native-compile","native-oracle"]:
            raise RuntimeError("Installed runtime metadata gate command set differs")
        for row in installed_commands:
            if row.get("returncode")!=0:raise RuntimeError("Installed runtime metadata gate command failed")
            for stream in ("stdout","stderr"):
                item=row[stream];p=Path(item["path"]);raw=p.read_bytes()
                if out/"mobi047-installed-assets" not in p.parents or p.is_symlink() or p.resolve()!=p or len(raw)!=item["bytes"] or hashlib.sha256(raw).hexdigest()!=item["sha256"]:
                    raise RuntimeError("Installed runtime metadata gate command log differs")
        report["mobi047_installed_assets_gate"]={"path":"mobi047-installed-assets/RESULT.json","bytes":len(installed_raw),
            "sha256":hashlib.sha256(installed_raw).hexdigest(),"metadata_cases":29,"recorded_actual_vectors":11,
            "old_java_checks":40,"new_java_checks":40,"native_checks":29,"phone_operations":0,"model_inference_tested":False}
        run("native-ctrip-form-history-evidence",[sys.executable,"-B",ROOT/"tests/native-ctrip-form-history-evidence/run_host.py",
            "--source",ROOT,"--output",out/"native-ctrip-form-history-evidence","--java-home",java_home,"--json-jar",json_jar])
        form_path=out/"native-ctrip-form-history-evidence/RESULT.json"
        form_raw=form_path.read_bytes();form=json.loads(form_raw)
        if (form.get("schema")!="hepta.ctrip-ordinary-form-evidence-host.v1" or form.get("all_pass") is not True
                or form.get("inputs_unchanged") is not True or form.get("tools_unchanged") is not True
                or form.get("cases")!=13 or form.get("assertions")!=51
                or form.get("phone_operations")!=0 or form.get("model_executed") is not False
                or len(form.get("stages",[]))!=2 or any(row.get("exit_code")!=0 for row in form["stages"])):
            raise RuntimeError("Complete ordinary Ctrip FORM producer gate differs")
        report["ordinary_form_history_evidence_gate"]={"path":"native-ctrip-form-history-evidence/RESULT.json",
            "bytes":len(form_raw),"sha256":hashlib.sha256(form_raw).hexdigest(),"cases":13,"assertions":51,
            "phone_operations":0,"business_verified":False}
        run("mobi047-bundle-import",[sys.executable,"-B",ROOT/"tests/mobi047-bundle-import/run_host.py",
            "--source",ROOT,"--output",out/"mobi047-bundle-import","--java-home",java_home,"--json-jar",json_jar])
        bundle_path=out/"mobi047-bundle-import/RESULT.json"
        bundle_raw=bundle_path.read_bytes();bundle=json.loads(bundle_raw)
        if (bundle.get("schema")!="hepta.mobi047-bundle-import-host-gate.v1" or bundle.get("all_pass") is not True
                or bundle.get("inputs_unchanged") is not True or bundle.get("phone_operations")!=0
                or bundle.get("native_model_executed") is not False
                or bundle.get("cases",{}).get("cases")!=31 or bundle.get("cases",{}).get("assertions")!=171
                or bundle.get("bundle_cases",{}).get("cases")!=37 or bundle.get("bundle_cases",{}).get("assertions")!=549
                or len(bundle.get("steps",[]))!=3 or any(row.get("exit_code")!=0 for row in bundle["steps"])):
            raise RuntimeError("Fixed Mobi047 ZIP import gate differs")
        report["mobi047_bundle_import_gate"]={"path":"mobi047-bundle-import/RESULT.json",
            "bytes":len(bundle_raw),"sha256":hashlib.sha256(bundle_raw).hexdigest(),
            "original_cases":31,"bundle_cases":37,"phone_operations":0,"real_full_model_import_tested":False}
        run("native-xiaomi-detail-scroll",[sys.executable,"-B",ROOT/"tests/native-xiaomi-detail-scroll/run_host.py",
            "--source",ROOT,"--output",out/"native-xiaomi-detail-scroll","--java-home",java_home,"--json-jar",json_jar])
        detail_raw=(out/"native-xiaomi-detail-scroll/RESULT.json").read_bytes();detail=json.loads(detail_raw)
        detail_cases=detail.get("cases",{})
        if (detail.get("schema")!="hepta.native-xiaomi-detail-scroll-host-gate.v1" or detail.get("all_pass") is not True
                or detail.get("inputs_unchanged") is not True or detail.get("phone_operations")!=0
                or detail.get("model_inference") is not False or detail.get("business_verified") is not False
                or detail.get("synthetic_pixel_capture") is not True or detail.get("synthetic_lifecycle_authority") is not True
                or detail.get("actual_original_ax_replay_performed") is not False
                or detail_cases.get("all_pass") is not True or detail_cases.get("cases")!=34
                or len(set(detail_cases.get("case_names",[])))!=34
                or len(detail.get("commands",[]))!=2 or any(row.get("exit_code")!=0 for row in detail["commands"])):
            raise RuntimeError("Xiaomi one-shot detail-scroll host fixture gate differs")
        report["native_xiaomi_detail_scroll_gate"]={"path":"native-xiaomi-detail-scroll/RESULT.json",
            "bytes":len(detail_raw),"sha256":hashlib.sha256(detail_raw).hexdigest(),"cases":34,
            "phone_operations":0,"synthetic_pixel_capture":True,"synthetic_lifecycle_authority":True,"business_verified":False}
        run("native-calendar-source-admission",[sys.executable,"-B",ROOT/"tests/native-calendar-source-admission/run_host.py",
            "--source",ROOT,"--output",out/"native-calendar-source-admission","--java-home",java_home,"--json-jar",json_jar])
        admission_root=out/"native-calendar-source-admission"
        admission_raw=(admission_root/"RESULT.json").read_bytes();admission=json.loads(admission_raw)
        new_cases=admission.get("cases",{});prior_cases=admission.get("original_session_cases",{})
        if (admission.get("schema")!="hepta.calendar081.source-admission-regression.v1"
                or admission.get("all_pass") is not True or admission.get("original_reproduction") is not False
                or admission.get("source_unchanged") is not True or admission.get("tools_unchanged") is not True
                or admission.get("source")!=str(ROOT.resolve()) or admission.get("phone_operations")!=0
                or admission.get("model_executions")!=0 or admission.get("android_inputs")!=0
                or new_cases.get("all_pass") is not True or new_cases.get("cases")!=16 or new_cases.get("assertions")!=52
                or new_cases.get("actual_LTC_waiter_router_adapter_and_fresh_producer") is not True
                or new_cases.get("synthetic_pixel_graph_installation_native_return_and_lifecycle_authority") is not True
                or new_cases.get("business_verified") is not False
                or prior_cases.get("all_pass") is not True or prior_cases.get("cases")!=18 or prior_cases.get("assertions")!=102
                or [r.get("name") for r in admission.get("stages",[])]!=["compile","admission","original-session"]
                or any(r.get("exit_code")!=0 for r in admission["stages"])
                or admission.get("source_inputs_before")!=admission.get("source_inputs_after")
                or admission.get("tools_before")!=admission.get("tools_after")):
            raise RuntimeError("Calendar initial source admission and later fresh-input gate differs")
        for rows,key,count in ((new_cases,"case_results",16),(prior_cases,"results",18)):
            values=rows.get(key,[])
            if (len(values)!=count or len({v.get("name") for v in values})!=count
                    or any(v.get("passed") is not True for v in values)):
                raise RuntimeError("Calendar source-admission actual case closure differs")
        for row in admission["source_inputs_before"]:
            p=Path(row["path"]).resolve()
            if ROOT.resolve() not in p.parents and admission_root.resolve() not in p.parents:
                raise RuntimeError("Calendar source-admission source escaped exact current source/output")
            data=p.read_bytes()
            if len(data)!=row["bytes"] or hashlib.sha256(data).hexdigest()!=row["sha256"]:
                raise RuntimeError("Calendar source-admission actual source changed")
        for stage in admission["stages"]:
            for key in ("stdout","stderr"):
                row=stage[key];p=Path(row["path"]).resolve()
                if admission_root.resolve() not in p.parents:
                    raise RuntimeError("Calendar source-admission log escaped current output")
                data=p.read_bytes()
                if len(data)!=row["bytes"] or hashlib.sha256(data).hexdigest()!=row["sha256"]:
                    raise RuntimeError("Calendar source-admission actual log changed")
        report["calendar_source_admission_gate"]={"path":"native-calendar-source-admission/RESULT.json",
            "bytes":len(admission_raw),"sha256":hashlib.sha256(admission_raw).hexdigest(),
            "new_cases":16,"new_assertions":52,"original_session_cases":18,"original_session_assertions":102,
            "initial_fresh_ms":2000,"action_ms":8000,"phone_operations":0,"business_verified":False}
        run("xiaomi-home-ordinary-read",[sys.executable,"-B",ROOT/"tests/native-xiaomi-home-ordinary-read/run_host.py",
            "--source",ROOT,"--output",out/"xiaomi-home-ordinary-read","--java-home",java_home,"--json-jar",json_jar])
        ordinary_root=out/"xiaomi-home-ordinary-read"
        ordinary_raw=(ordinary_root/"RESULT.json").read_bytes();ordinary=json.loads(ordinary_raw)
        if (ordinary.get("schema")!="hepta.xiaomi-home-ordinary-read.host.v1" or ordinary.get("all_pass") is not True
                or ordinary.get("inputs_unchanged") is not True or ordinary.get("tools_unchanged") is not True
                or ordinary.get("case_count")!=49 or ordinary.get("assertions")!=962 or ordinary.get("phone_operations")!=0
                or ordinary.get("android_execution") is not False or ordinary.get("model_executed") is not False
                or ordinary.get("business_completion_verified") is not False
                or ordinary.get("actual_phone_request_remains_failed") is not True or ordinary.get("actual_C_available") is not False
                or ordinary.get("input_before")!=ordinary.get("input_after") or ordinary.get("tools_before")!=ordinary.get("tools_after")
                or [r.get("name") for r in ordinary.get("stages",[])]!=["compile","actual-pair","original-initial-cases","ordinary-cases"]
                or any(r.get("exit_code")!=0 for r in ordinary["stages"])):
            raise RuntimeError("Xiaomi ordinary HOME current producer and original initial cases differ")
        for rows in (ordinary["input_before"],ordinary["compiled_sources"]):
            for row in rows:
                q=Path(row["path"]).resolve()
                if ROOT.resolve() not in q.parents and ordinary_root.resolve() not in q.parents:
                    raise RuntimeError("Xiaomi ordinary HOME source escaped current source/output")
                data=q.read_bytes()
                if len(data)!=row["bytes"] or hashlib.sha256(data).hexdigest()!=row["sha256"]:
                    raise RuntimeError("Xiaomi ordinary HOME current input changed")
        for stage in ordinary["stages"]:
            for key in ("stdout","stderr"):
                row=stage[key];q=Path(row["path"]).resolve()
                if ordinary_root.resolve() not in q.parents:raise RuntimeError("Xiaomi ordinary HOME log escaped output")
                data=q.read_bytes()
                if len(data)!=row["bytes"] or hashlib.sha256(data).hexdigest()!=row["sha256"]:
                    raise RuntimeError("Xiaomi ordinary HOME log changed")
        case_counts=[]
        for key in ("actual_pair","initial_cases","ordinary_cases","extraction"):
            row=ordinary[key];q=Path(row["path"]).resolve()
            if ordinary_root.resolve() not in q.parents:raise RuntimeError("Xiaomi ordinary HOME evidence escaped output")
            data=q.read_bytes()
            if len(data)!=row["bytes"] or hashlib.sha256(data).hexdigest()!=row["sha256"]:
                raise RuntimeError("Xiaomi ordinary HOME evidence changed")
            obj=json.loads(data)
            if key=="extraction":
                producer=obj.get("actual_service",{});actual_service=ROOT/"src/org/trillionnium/hepta/local/HeptaAccessibilityService.java"
                actual_bytes=actual_service.read_bytes()
                if (producer.get("path")!=str(actual_service) or producer.get("bytes")!=len(actual_bytes)
                        or producer.get("sha256")!=hashlib.sha256(actual_bytes).hexdigest()
                        or obj.get("compiled_pure_sources_from_current_source") is not True
                        or obj.get("post_persistence_C_is_explicit_host_input") is not True
                        or len(obj.get("current_complete_members",[]))!=12 or len(obj.get("current_logic_splices",[]))!=5):
                    raise RuntimeError("Xiaomi ordinary HOME must compile the exact current producer")
            else:
                if obj.get("all_pass") is not True:raise RuntimeError("Xiaomi ordinary HOME case result failed")
                case_counts.append(obj["cases"])
        if case_counts!=[1,26,22]:raise RuntimeError("Xiaomi ordinary HOME original/new cases differ")
        report["xiaomi_home_ordinary_read_gate"]={"path":"xiaomi-home-ordinary-read/RESULT.json",
            "bytes":len(ordinary_raw),"sha256":hashlib.sha256(ordinary_raw).hexdigest(),"cases":49,"assertions":962,
            "actual_phone_request_remains_failed":True,"post_persistence_C_is_explicit_host_input":True,
            "phone_operations":0,"business_verified":False}
        run("mobi047-task-deadline",[sys.executable,"-B",ROOT/"tests/native-mobi-task-deadline/run_host.py",
            "--source",ROOT,"--output",out/"mobi047-task-deadline","--java-home",java_home,"--json-jar",json_jar])
        deadline_root=out/"mobi047-task-deadline"
        deadline_raw=(deadline_root/"RESULT.json").read_bytes();deadline=json.loads(deadline_raw)
        if (deadline.get("schema")!="hepta.mobi047.task-deadline-regression.v1" or deadline.get("all_pass") is not True
                or deadline.get("inputs_unchanged") is not True or deadline.get("inputs_before")!=deadline.get("inputs_after")
                or deadline.get("phone_operations")!=0 or deadline.get("native_process_launched") is not False
                or deadline.get("native_model_executed") is not False or deadline.get("actual_native_RUN_sent") is not False
                or deadline.get("actual080_third_cause_proven") is not False
                or deadline.get("total_cases")!=24 or deadline.get("total_assertions")!=94
                or [r.get("name") for r in deadline.get("commands",[])]!=["compile-current","original-lifecycle","deadline-current","compile-historical","original-race-reproduced"]
                or any(r.get("exit_code")!=0 for r in deadline["commands"])):
            raise RuntimeError("Mobi original task deadline and lifecycle gate differs")
        permitted_tools={str(java_home/"bin/java"),str(java_home/"bin/javac"),str(json_jar)}
        deadline_outer={row["path"]:row["sha256"] for row in report["source_inputs"]}
        for row in deadline["inputs_before"]:
            p=Path(row["path"]);data=p.read_bytes()
            if (p.is_symlink() or p.resolve()!=p or
                    ROOT not in p.parents and deadline_root not in p.parents and str(p) not in permitted_tools or
                    len(data)!=row["bytes"] or hashlib.sha256(data).hexdigest()!=row["sha256"]):
                raise RuntimeError("Mobi deadline actual input closure differs")
            if ROOT in p.parents and deadline_outer.get(str(p.relative_to(ROOT)))!=row["sha256"]:
                raise RuntimeError("Mobi deadline source input is outside the canonical input map")
        for row in deadline["all_generated_class_files"]+[v for stage in deadline["commands"] for v in (stage["stdout"],stage["stderr"])]+[v["file"] for v in deadline["case_results"]]:
            p=Path(row["path"]);data=p.read_bytes()
            if (p.is_symlink() or p.resolve()!=p or deadline_root not in p.parents or
                    len(data)!=row["bytes"] or hashlib.sha256(data).hexdigest()!=row["sha256"]):
                raise RuntimeError("Mobi deadline actual generated output differs")
        case_values=[json.loads(Path(r["file"]["path"]).read_bytes()) for r in deadline["case_results"]]
        if ([len(v.get("cases",[])) for v in case_values]!=[12,11,1]
                or any(v.get("all_pass") is not True for v in case_values)
                or any(c.get("passed") is not True for v in case_values for c in v["cases"])):
            raise RuntimeError("Mobi original/new actual case results differ")
        report["mobi047_task_deadline_gate"]={"path":"mobi047-task-deadline/RESULT.json",
            "bytes":len(deadline_raw),"sha256":hashlib.sha256(deadline_raw).hexdigest(),
            "original_cases":12,"new_budget_cases":11,"original_race_cases":1,
            "actual080_third_cause_proven":False,"phone_operations":0,"native_model_executed":False}
        run("notes-fixed-intent-fresh",[sys.executable,"-B",ROOT/"tests/notes-fixed-intent-fresh/run_host.py",
            "--source",ROOT,"--output",out/"notes-fixed-intent-fresh","--java-home",java_home])
        report["notes_fixed_intent_fresh_gate"]=host_gate082.notes(ROOT,out,java_home,json_jar,report["source_inputs"])
        run("native-calendar-crop-candidates",[sys.executable,"-B",ROOT/"tests/native-calendar-crop-candidates/run_host.py",
            "--root",ROOT,"--out",out/"native-calendar-crop-candidates"])
        report["native_calendar_crop_candidates_gate"]=host_gate083.calendar_crop_current(ROOT,out,java_home,json_jar,report["source_inputs"])
        run("native-xiaomi-initial-census-diagnostics",[sys.executable,"-B",ROOT/"tests/native-xiaomi-initial-census-diagnostics/run_host.py",
            "--source",ROOT,"--output",out/"native-xiaomi-initial-census-diagnostics","--java-home",java_home,"--json-jar",json_jar])
        report["xiaomi_initial_census_diagnostics_gate"]=host_gate082.initial_diagnostics(ROOT,out,java_home,json_jar,report["source_inputs"])
        # Four current083 gates follow every original ordered082 member.
        run("native-xiaomi-preview-navigation",[sys.executable,"-B",ROOT/"tests/native-xiaomi-preview-navigation/run_host.py",
            "--source",ROOT,"--output",out/"native-xiaomi-preview-navigation","--java-home",java_home,"--json-jar",json_jar])
        report["native_xiaomi_preview_navigation_gate"]=host_gate083.shopping(ROOT,out,java_home,json_jar,report["source_inputs"])
        run("native-calendar-final-input",[sys.executable,"-B",ROOT/"tests/native-calendar-final-input/run_host.py",
            "--source",ROOT,"--output",out/"native-calendar-final-input","--java-home",java_home,"--json-jar",json_jar],timeout=720)
        report["native_calendar_final_input_gate"]=host_gate083.calendar(ROOT,out,java_home,json_jar,report["source_inputs"])
        run("xiaomi-home-initial-sampling",[sys.executable,"-B",ROOT/"tests/native-xiaomi-home-initial-sampling/run_host.py",
            "--source",ROOT,"--output",out/"xiaomi-home-initial-sampling","--java-home",java_home,"--json-jar",json_jar])
        report["xiaomi_home_initial_sampling_gate"]=host_gate083.initial_home(ROOT,out,java_home,json_jar,report["source_inputs"])
        run("mobi-notes-prompt",[sys.executable,"-B",ROOT/"tests/mobi-notes-prompt/run_host.py",
            "--source",ROOT,"--output",out/"mobi-notes-prompt","--java-home",java_home,"--json-jar",json_jar,
            "--baseline-source",host_gate083.BASE_SOURCE,"--fixture-result",out/"task-completion/RESULT.json"])
        report["mobi_notes_prompt_gate"]=host_gate083.notes_prompt(ROOT,out,java_home,json_jar,report["source_inputs"])
        host_gate083.require_check_order(report["checks"])
        run("mobi047-prefill512-profile",[sys.executable,"-B",ROOT/"tests/mobi047-prefill512/run_canonical.py",
            "--source",ROOT,"--output",out/"mobi047-prefill512-profile","--java-home",java_home,"--json-jar",json_jar])
        report["mobi047_prefill512_profile_gate"]=host_gate084.profile(ROOT,out,java_home,json_jar,report["source_inputs"])
        host_gate084.require_check_order(report["checks"])
        # Current085 gates follow the exact original173 order; all dependencies
        # refer to products from this same complete canonical invocation.
        run("natural-owner-entry",[sys.executable,"-B",ROOT/"tests/natural-owner-entry/run_host.py",
            "--source",ROOT,"--output",out/"natural-owner-entry","--java-home",java_home,"--json-jar",json_jar],timeout=720)
        report["natural_owner_entry_gate"]=host_gate085.natural(ROOT,out,java_home,json_jar,report["source_inputs"])
        run("native-ctrip-city-probe",[sys.executable,"-B",ROOT/"tests/native-ctrip-city-probe/run_host.py",
            "--source-root",ROOT,"--output-dir",out/"native-ctrip-city-probe"])
        report["native_ctrip_city_probe_gate"]=host_gate085.city(ROOT,out,java_home,json_jar,report["source_inputs"])
        run("native-xiaomi-ordinary-preview",[sys.executable,"-B",ROOT/"tests/native-xiaomi-ordinary-preview/run_host.py",
            "--source",ROOT,"--output",out/"native-xiaomi-ordinary-preview",
            "--ui-result",out/"xiaomi-vl-automatic/RESULT.json",
            "--sampling-result",out/"xiaomi-home-initial-sampling/RESULT.json",
            "--task-result",out/"task-completion/RESULT.json",
            "--navigation-result",out/"native-xiaomi-preview-navigation/RESULT.json"],timeout=720)
        report["native_xiaomi_ordinary_preview_gate"]=host_gate085.ordinary(ROOT,out,java_home,json_jar,report["source_inputs"])
        run("native-xiaomi-screenshot-refusal",[sys.executable,"-B",ROOT/"tests/native-xiaomi-screenshot-refusal/run_host.py",
            "--source",ROOT,"--output",out/"native-xiaomi-screenshot-refusal",
            "--fixture-result",out/"xiaomi-home-initial-sampling/RESULT.json",
            "--actual-census",Path("/home/alex/hepta-razr-xiaomi-stagea083-actual27d964-20261128-model-r1/capture-r1/files/control-tasks/27d964d0473a431ba315815388b2a34e/failed-native-census.json")],timeout=720)
        report["native_xiaomi_screenshot_refusal_gate"]=host_gate085.refusal(ROOT,out,java_home,json_jar,report["source_inputs"])
        run("native-calendar-local-ocr",[sys.executable,"-B",ROOT/"tests/native-calendar-local-ocr/run_host.py",
            "--source",ROOT,"--output",out/"native-calendar-local-ocr"])
        report["native_calendar_local_ocr_gate"]=host_gate085.ocr(ROOT,out,java_home,json_jar,report["source_inputs"])
        host_gate085.require_check_order(report["checks"])
        run("gemma4-visual",[sys.executable,"-B",ROOT/"tests/gemma4-visual/run_host.py",
            "--source",ROOT,"--output",out/"gemma4-visual","--java-home",java_home,"--json-jar",json_jar],timeout=720)
        report["gemma4_visual_gate"]=host_gate086.gemma(ROOT,out,java_home,json_jar,report["source_inputs"])
        run("native-ctrip-post-effect-read",[sys.executable,"-B",ROOT/"tests/native-ctrip-post-effect-read/run_host.py",
            "--source",ROOT,"--output",out/"native-ctrip-post-effect-read","--java-home",java_home,"--json-jar",json_jar])
        report["native_ctrip_post_effect_read_gate"]=host_gate086.ctrip_read(ROOT,out,java_home,json_jar,report["source_inputs"])
        run("native-xiaomi-home-initial-seed",[sys.executable,"-B",ROOT/"tests/native-xiaomi-home-initial-seed/run_host.py",
            "--source",ROOT,"--parent-result",out/"xiaomi-home-initial-sampling/RESULT.json",
            "--output",out/"native-xiaomi-home-initial-seed","--java-home",java_home,"--json-jar",json_jar])
        report["native_xiaomi_home_initial_seed_gate"]=host_gate086.xiaomi_seed(ROOT,out,java_home,json_jar,report["source_inputs"])
        host_gate086.require_check_order(report["checks"])
        # Current087 additions execute after every original181 member.
        run("mobi047-checkpoint0",[sys.executable,"-B",ROOT/"tests/mobi047-checkpoint0/run_host.py",
            "--source",ROOT,"--output",out/"mobi047-checkpoint0","--java-home",java_home,"--json-jar",json_jar],timeout=720)
        report["mobi047_checkpoint0_gate"]=host_gate087.checkpoint(ROOT,out,java_home,json_jar,report["source_inputs"])
        run("public-profile-first-history-refusal",[sys.executable,"-B",ROOT/"tests/public-profile-first-history-refusal/run_host.py",
            "--source",ROOT,"--output",out/"public-profile-first-history-refusal","--base-gate",out/"foreground-concurrency/RESULT.json"])
        report["public_profile_first_history_refusal_gate"]=host_gate087.first_refusal(ROOT,out,java_home,json_jar,report["source_inputs"])
        run("owned-recents-projection",[sys.executable,"-B",ROOT/"tests/owned-recents-projection/run_host.py",
            "--source",ROOT,"--output",out/"owned-recents-projection","--base-gate",out/"foreground-concurrency/RESULT.json"])
        report["owned_recents_projection_gate"]=host_gate087.owned(ROOT,out,java_home,json_jar,report["source_inputs"])
        run("bootstrap-profile-absence",[sys.executable,"-B",ROOT/"tests/bootstrap-profile-absence/run_host.py",
            "--source",ROOT,"--output",out/"bootstrap-profile-absence","--base-gate",out/"foreground-concurrency/RESULT.json",
            "--java-home",java_home,"--json-jar",json_jar])
        report["bootstrap_profile_absence_gate"]=host_gate087.bootstrap(ROOT,out,java_home,json_jar,report["source_inputs"])
        host_gate087.require_check_order(report["checks"])
        if json_jar.read_bytes()!=json_bytes: raise RuntimeError("Host JSON dependency changed during checks")
        if all_inputs()!=report["source_inputs"]: raise RuntimeError("Source changed during host checks")
        report["all_pass"]=True
    except Exception as error:
        report["error"]=str(error)
    finally:
        report["finished_host_wall_ms"]=int(time.time()*1000)
        (out/"HOST-CHECKS.json").write_text(json.dumps(report,indent=2,ensure_ascii=False)+"\n")
    print(json.dumps({k:report.get(k) for k in ("scope","all_pass","android_compiled","phone_tested","error")},ensure_ascii=False))
    return 0 if report["all_pass"] else 1


if __name__=="__main__":sys.exit(main())
