package org.trillionnium.hepta.local;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Bounded order-preview progress after the existing model-selected SKU entry.
 *
 * This type neither recognizes an Android page nor grants an input. A reviewed
 * version-specific page reader must supply the detached facts, and the original
 * Session/Domain/Attempt/ActionGuard must authorize and prove each effect. The
 * result remains a candidate for the original terminal owner/worker/cleanup
 * checks. No method submits an order, pays, retries or changes a saved preference.
 */
final class NativeXiaomiOrderPreviewProtocol {
    static final String SELECT_VARIANT = "preview_select_requested_variant";
    static final String SET_ONE = "preview_set_quantity_one";
    static final String OPEN_CONFIRMATION = "preview_open_confirmation";
    static final String RESULT_SCHEMA = "hepta.native-xiaomi-order-preview-candidate.v1";
    static final long TRANSITION_MS = 13000L;
    private static final String PACKAGE = "com.xiaomi.shop";
    private static final Set<String> IDENTITY = set("task_id", "owner_sha256", "goal_sha256",
            "execution_target_sha256", "authorization_sha256", "selection_sha256", "installed_set_sha256",
            "profile_target_sha256", "user_id", "user_serial", "full_uid", "profile_task_id",
            "profile_parent_task_id", "profile_task_token_id", "background_generation", "display_id");

    enum Phase { SKU, AWAITING_VARIANT, AWAITING_QUANTITY, AWAITING_CONFIRMATION, CONFIRMATION, REFUSED, RETIRED }

    /** Immutable identity copied from the live production Session, never from a
     * model response or the currently displayed text. */
    static final class Owner {
        final Map<String,Object> identity;
        final String model, variant;
        final int quantity;
        final BigDecimal cap;
        Owner(Map<String,Object> identity, String model, String variant, int quantity, String cap) {
            need(identity != null && identity.keySet().equals(IDENTITY), "complete original identity required");
            for (String k : Arrays.asList("owner_sha256", "goal_sha256", "execution_target_sha256",
                    "authorization_sha256", "selection_sha256", "installed_set_sha256", "profile_target_sha256"))
                need(hash(identity.get(k)), "original identity hash: " + k);
            need(id(identity.get("task_id")) && uuid(identity.get("background_generation")), "task and lease required");
            long user = integer(identity.get("user_id")), serial = integer(identity.get("user_serial"));
            long uid = integer(identity.get("full_uid")), display = integer(identity.get("display_id"));
            need(user == 10 && serial == 10 && uid / 100000L == user && uid % 100000L >= 10000
                    && uid % 100000L < 90000 && display > 1 && display <= Integer.MAX_VALUE,
                    "one explicitly selected managed instance on an owned virtual display required");
            long task = integer(identity.get("profile_task_id")), parent = integer(identity.get("profile_parent_task_id"));
            need(task > 0 && task <= Integer.MAX_VALUE && parent > 0 && parent <= Integer.MAX_VALUE
                    && task != parent && uuid(identity.get("profile_task_token_id")),
                    "original profile leaf, parent and task token required");
            need("AX3000T".equals(model) && "白色".equals(variant) && quantity == 1,
                    "only the complete reviewed one-unit white AX3000T owner is supported");
            this.identity = frozen(identity); this.model = model; this.variant = variant;
            this.quantity = quantity; this.cap = money(cap);
        }
    }

    /** Only page-reader output. A Frame alone is not a current-frame capability. */
    static final class Frame {
        final Map<String,Object> identity;
        final String observation, recordSha, censusSha, packageName, profileWindowSha;
        final long captured;
        final int window, rotation;
        Frame(Map<String,Object> identity, String observation, String recordSha, String censusSha,
                String packageName, String profileWindowSha, long captured, int window, int rotation) {
            need(identity != null && id(observation) && hash(recordSha) && hash(censusSha)
                    && PACKAGE.equals(packageName) && hash(profileWindowSha) && captured >= 0
                    && window >= 0 && rotation >= 0 && rotation <= 3, "complete observed frame required");
            this.identity = frozen(identity); this.observation = observation; this.recordSha = recordSha;
            this.censusSha = censusSha; this.packageName = packageName; this.profileWindowSha = profileWindowSha;
            this.captured = captured; this.window = window; this.rotation = rotation;
        }
        Map<String,Object> evidence() {
            Map<String,Object> v = copy(identity); v.put("observation_id", observation);
            v.put("phone_observation_record_sha256", recordSha); v.put("complete_census_sha256", censusSha);
            v.put("package", packageName); v.put("profile_window_sha256", profileWindowSha);
            v.put("captured_elapsed_ms", captured); v.put("window_id", window); v.put("rotation", rotation);
            return frozen(v);
        }
    }

    /** Exact observed target. The original service must still obtain its own
     * NodeRef and compare the complete current census immediately before effect. */
    static final class Target {
        final String node, label, path, referenceSha;
        final boolean editable;
        Target(String node, String label, String path, String referenceSha, boolean editable) {
            need(node != null && node.matches("n[0-9]{1,4}") && label != null && !label.isEmpty()
                    && label.length() <= 96 && path != null && path.matches("0(?:/[0-9]{1,4}){0,63}")
                    && hash(referenceSha), "exact observed target and original reference required");
            need(!forbidden(label), "submission or payment target is never allowed");
            this.node = node; this.label = label; this.path = path; this.referenceSha = referenceSha;
            this.editable = editable;
        }
        Map<String,Object> evidence() {
            Map<String,Object> v = map(); v.put("node_id", node); v.put("node_label", label);
            v.put("tree_path", path); v.put("node_reference_sha256", referenceSha); v.put("editable", editable);
            return frozen(v);
        }
    }

    /** Qualification of one exact installed-version navigation route. The
     * concrete page adapter must bind this to reviewed original before/after
     * captures; a label such as '立即购买' is insufficient by itself. */
    static final class NavigationRoute {
        final String layoutSha, routeSha, nodePath, nodeLabel;
        NavigationRoute(String layoutSha, String routeSha, String nodePath, String nodeLabel) {
            need(hash(layoutSha) && hash(routeSha) && nodePath != null
                    && nodePath.matches("0(?:/[0-9]{1,4}){0,63}") && nodeLabel != null
                    && !nodeLabel.isEmpty() && !forbidden(nodeLabel), "reviewed navigation-only route required");
            this.layoutSha = layoutSha; this.routeSha = routeSha; this.nodePath = nodePath; this.nodeLabel = nodeLabel;
        }
        void require(Target t) {
            need(t != null && !t.editable && nodePath.equals(t.path) && nodeLabel.equals(t.label),
                    "current checkout navigation differs from the reviewed route");
        }
    }

    /** Complete SKU facts from one page. Unknown values must remain null and
     * cause refusal; they must not be filled with the requested owner values. */
    static final class Sku {
        final Frame frame;
        final String observedModel, selectedVariant, currency, unitAmount, layoutSha;
        final Integer quantity;
        final Target requestedVariant, quantityEditor, checkout;
        final NavigationRoute route;
        Sku(Frame frame, String observedModel, String selectedVariant, Integer quantity,
                String currency, String unitAmount, String layoutSha, Target requestedVariant,
                Target quantityEditor, Target checkout, NavigationRoute route) {
            need(frame != null && hash(layoutSha), "one qualified SKU layout required");
            this.frame = frame; this.observedModel = observedModel; this.selectedVariant = selectedVariant;
            this.quantity = quantity; this.currency = currency; this.unitAmount = unitAmount;
            this.layoutSha = layoutSha; this.requestedVariant = requestedVariant; this.quantityEditor = quantityEditor;
            this.checkout = checkout; this.route = route;
        }
    }

    /** The complete total comes from the confirmation page, including its
     * displayed shipping/discount result. A product unit price is never a total. */
    static final class Confirmation {
        final Frame frame;
        final String observedModel, observedVariant, currency, unitAmount, totalAmount, layoutSha;
        final int quantity, lineItems;
        Confirmation(Frame frame, String model, String variant, int quantity, int lineItems,
                String currency, String unitAmount, String totalAmount, String layoutSha) {
            need(frame != null && hash(layoutSha), "one qualified confirmation layout required");
            this.frame = frame; observedModel = model; observedVariant = variant; this.quantity = quantity;
            this.lineItems = lineItems; this.currency = currency; this.unitAmount = unitAmount;
            this.totalAmount = totalAmount; this.layoutSha = layoutSha;
        }
        Map<String,Object> values() {
            Map<String,Object> v = map(); v.put("model", observedModel); v.put("variant", observedVariant);
            v.put("quantity", quantity); v.put("line_items", lineItems); v.put("currency", currency);
            v.put("unit_amount", unitAmount); v.put("confirmation_total", totalAmount); v.put("layout_sha256", layoutSha);
            return frozen(v);
        }
    }

    static final class Offer {
        final NativeXiaomiOrderPreviewProtocol protocol;
        final Frame before;
        final Target target;
        final String purpose, literal;
        private Offer(NativeXiaomiOrderPreviewProtocol p, Frame f, Target n, String purpose, String literal) {
            protocol = p; before = f; target = n; this.purpose = purpose; this.literal = literal;
        }
        void requireDecision(String observation, String pkg, String action, String node, String label, String text) {
            need(before.observation.equals(observation) && PACKAGE.equals(pkg) && target.node.equals(node)
                    && target.label.equals(label) && (literal == null ? "click".equals(action) && text == null
                    : "type".equals(action) && literal.equals(text)), "same current model decision required");
        }
        Map<String,Object> evidence() {
            Map<String,Object> v = map(); v.put("schema", "hepta.native-xiaomi-order-preview-offer.v1");
            v.put("purpose", purpose); v.put("before", before.evidence()); v.put("target", target.evidence());
            v.put("literal_type_text", literal); v.put("query_and_card_history", protocol.history);
            v.put("original_service_guard_required", true); v.put("model_choice_required", true);
            v.put("order_submission_authorized", false); v.put("payment_authorized", false);
            v.put("grants_service_dispatch", false); return frozen(v);
        }
    }

    final Owner owner;
    final Map<String,Object> history;
    final long taskDeadline, leaseDeadline;
    private final Set<String> spent = new TreeSet<String>();
    private final List<Map<String,Object>> transitions = new ArrayList<Map<String,Object>>();
    private Phase phase = Phase.SKU;
    private Frame current;
    private Offer offered, pending;
    private String pendingRun, pendingActionSha;
    private long effectFinished = -1, transitionDeadline = -1;
    private Confirmation firstConfirmation, finalConfirmation;
    private String failure;

    NativeXiaomiOrderPreviewProtocol(Owner owner, Frame afterSelector, Map<String,Object> history,
            long originalTaskDeadline, long originalLeaseDeadline) {
        need(owner != null && afterSelector != null && history != null
                && history.keySet().equals(set("query_sha256", "card_detail_sha256", "selector_effect_sha256")),
                "original query, same-card detail and returned selector effect required");
        for (Object v : history.values()) need(hash(v), "original evidence digest required");
        this.owner = owner; this.history = frozen(history); taskDeadline = originalTaskDeadline;
        leaseDeadline = originalLeaseDeadline; requireFrame(afterSelector, afterSelector.captured);
        current = afterSelector;
    }

    synchronized Offer inspectSku(Sku page, long now) {
        live(now); need(page != null, "actual SKU page required");
        try {
            need(phase == Phase.SKU || phase == Phase.AWAITING_VARIANT || phase == Phase.AWAITING_QUANTITY,
                    "SKU controls cannot replace an expected or verified confirmation page");
            requireFrame(page.frame, now); requireNext(page.frame);
            need(owner.model.equals(page.observedModel), "actual SKU model differs");
            need("CNY".equals(page.currency) && money(page.unitAmount).compareTo(owner.cap) <= 0,
                    "actual unit price is missing or above budget");
            if (pending != null) {
                need(effectFinished >= 0, "original model effect has not returned and drained");
                if (SELECT_VARIANT.equals(pending.purpose)) need(owner.variant.equals(page.selectedVariant),
                        "fresh observed selection does not equal the requested variant");
                else if (SET_ONE.equals(pending.purpose)) need(Integer.valueOf(1).equals(page.quantity),
                        "fresh quantity is not one");
                else throw new IllegalArgumentException("checkout must produce the actual confirmation page");
                sealTransition(page.frame); phase = Phase.SKU;
            }
            current = page.frame; offered = null;
            if (!owner.variant.equals(page.selectedVariant)) {
                need(page.selectedVariant != null && page.requestedVariant != null
                        && owner.variant.equals(page.requestedVariant.label) && !page.requestedVariant.editable,
                        "complete observed requested variant control required");
                return offer(page.frame, page.requestedVariant, SELECT_VARIANT, null);
            }
            need(page.quantity != null && page.quantity > 0 && page.quantity <= 99, "observed quantity required");
            if (page.quantity != 1) {
                need(page.quantityEditor != null && page.quantityEditor.editable, "observed quantity editor required");
                return offer(page.frame, page.quantityEditor, SET_ONE, "1");
            }
            need(page.route != null && page.layoutSha.equals(page.route.layoutSha),
                    "checkout navigation route is not qualified from actual captures");
            page.route.require(page.checkout);
            return offer(page.frame, page.checkout, OPEN_CONFIRMATION, null);
        } catch (RuntimeException refused) { refuse(refused.getMessage()); throw refused; }
    }

    private Offer offer(Frame frame, Target target, String purpose, String literal) {
        need(!spent.contains(purpose) && pending == null, "original one-use action budget exhausted");
        offered = new Offer(this, frame, target, purpose, literal); return offered;
    }

    /** Called only while the same original Session has journaled this actual
     * model action. Spending this slot does not create an ActionGuard. */
    synchronized void reserve(Offer offer, String run, String actionSha, long now) {
        live(now); need(offer != null && offer == offered && offer.protocol == this && offer.before == current
                && pending == null && id(run) && hash(actionSha), "same offered current model attempt required");
        requireFrame(current, now); need(spent.add(offer.purpose), "one-use preview action already spent");
        offered = null; pending = offer; pendingRun = run; pendingActionSha = actionSha;
        effectFinished = -1; transitionDeadline = -1;
        phase = SELECT_VARIANT.equals(offer.purpose) ? Phase.AWAITING_VARIANT
                : SET_ONE.equals(offer.purpose) ? Phase.AWAITING_QUANTITY : Phase.AWAITING_CONFIRMATION;
    }

    /** Progress only: the caller must have consumed the same held private
     * original ActionGuard's returned-and-drained receipt before calling here.
     * This cannot turn a JSON/boolean receipt into dispatch authority. */
    synchronized void returned(Offer offer, String run, String actionSha, String actualReceiptSha, long finished) {
        live(finished); need(offer != null && offer == pending && run.equals(pendingRun)
                && actionSha.equals(pendingActionSha) && hash(actualReceiptSha)
                && effectFinished < 0 && finished > current.captured, "same once-only returned model effect required");
        effectFinished = finished;
        transitionDeadline = Math.min(Math.min(taskDeadline, leaseDeadline), Math.addExact(finished, TRANSITION_MS));
        Map<String,Object> row = map(); row.put("offer", offer.evidence()); row.put("model_run_id", run);
        row.put("action_sha256", actionSha); row.put("original_action_receipt_sha256", actualReceiptSha);
        row.put("finished_elapsed_ms", finished); row.put("original_transition_deadline_elapsed_ms", transitionDeadline);
        transitions.add(frozen(row));
    }

    synchronized void inspectConfirmation(Confirmation page, long now) {
        live(now);
        try {
            need(page != null && (phase == Phase.AWAITING_CONFIRMATION || phase == Phase.CONFIRMATION),
                    "confirmation requires the original checkout-navigation attempt");
            requireFrame(page.frame, now); requireNext(page.frame);
            need(owner.model.equals(page.observedModel) && owner.variant.equals(page.observedVariant)
                    && page.quantity == owner.quantity && page.lineItems == 1 && "CNY".equals(page.currency),
                    "actual confirmation product, selected variant, quantity or currency differs");
            money(page.unitAmount);
            need(money(page.totalAmount).compareTo(owner.cap) <= 0, "complete confirmation total exceeds owner budget");
            if (phase == Phase.AWAITING_CONFIRMATION) {
                need(pending != null && OPEN_CONFIRMATION.equals(pending.purpose) && effectFinished >= 0,
                        "same returned checkout navigation required");
                sealTransition(page.frame); firstConfirmation = page; phase = Phase.CONFIRMATION;
            } else {
                need(firstConfirmation != null && now < transitionDeadline
                        && !firstConfirmation.frame.observation.equals(page.frame.observation)
                        && page.frame.captured > firstConfirmation.frame.captured
                        && firstConfirmation.values().equals(page.values()), "independent stable confirmation read required");
                finalConfirmation = page;
            }
            current = page.frame; offered = null;
        } catch (RuntimeException refused) { refuse(refused.getMessage()); throw refused; }
    }

    synchronized Map<String,Object> candidate(Frame exactFinal, long now) {
        live(now);
        need(phase == Phase.CONFIRMATION && pending == null && finalConfirmation != null
                && exactFinal == current && finalConfirmation.frame == current && now < transitionDeadline,
                "two complete current confirmation reads required");
        Map<String,Object> v = map(); v.put("schema", RESULT_SCHEMA); v.putAll(owner.identity);
        v.put("query_and_card_history", history); v.put("transitions", new ArrayList<Map<String,Object>>(transitions));
        v.put("first_confirmation", firstConfirmation.frame.evidence()); v.put("current_frame", current.evidence());
        v.put("confirmation", finalConfirmation.values()); v.put("same_item_two_observations", true);
        v.put("selected_variant_verified", true); v.put("quantity_verified", true); v.put("checkout_total_verified", true);
        v.put("confirmation_page_reached", true); v.put("order_submitted", false); v.put("payment_dispatched", false);
        v.put("business_verified_before_terminal", false); v.put("terminal_owner_worker_cleanup_required", true);
        v.put("grants_action_authority", false); return frozen(v);
    }

    synchronized void failedAttempt(String reason) { refuse(reason); }
    synchronized void retire() { phase = Phase.RETIRED; offered = null; pending = null; finalConfirmation = null; }
    synchronized Phase phase() { return phase; }
    synchronized String failure() { return failure; }

    private void sealTransition(Frame after) {
        need(pending != null && effectFinished >= 0 && after.captured > effectFinished
                && after.captured < transitionDeadline, "new observation outside original transition interval");
        Map<String,Object> row = copy(transitions.remove(transitions.size() - 1)); row.put("after", after.evidence());
        transitions.add(frozen(row)); pending = null; pendingRun = null; pendingActionSha = null;
    }
    private void requireNext(Frame f) {
        if (f == current) { need(pending == null, "old source cannot prove an effect"); return; }
        need(!f.observation.equals(current.observation) && f.captured > current.captured,
                "fresh distinct observation required");
        need(f.rotation == current.rotation, "rotation changed");
        // The selected confirmation navigation may open a different window in
        // the same original owned profile task. The complete task identity was
        // checked above; no other transition may replace its source window.
        need(f.window == current.window || pending != null && OPEN_CONFIRMATION.equals(pending.purpose),
                "window changed outside the original confirmation navigation");
        if (pending != null) need(effectFinished >= 0 && f.captured > effectFinished && f.captured < transitionDeadline,
                "effect must precede fresh complete page");
    }
    private void requireFrame(Frame f, long now) {
        need(f != null && owner.identity.equals(f.identity) && PACKAGE.equals(f.packageName)
                && now >= f.captured && now < taskDeadline && now < leaseDeadline,
                "original owner, instance, lease, display or clock changed");
    }
    private void live(long now) {
        need(phase != Phase.REFUSED && phase != Phase.RETIRED && now >= 0 && now < taskDeadline && now < leaseDeadline,
                "original preview retired, refused or expired");
    }
    private void refuse(String why) { failure = why; phase = Phase.REFUSED; offered = null; pending = null; finalConfirmation = null; }
    private static boolean forbidden(String label) {
        label=java.text.Normalizer.normalize(label,java.text.Normalizer.Form.NFKC)
                .replaceAll("[\\p{Cf}\\s]","").toLowerCase(java.util.Locale.ROOT);
        return label.contains("提交订单") || label.contains("确认下单") || label.contains("立即下单")
                || label.contains("去支付") || label.contains("付款") || label.contains("支付")
                || label.contains("确认购买") || label.contains("免密") || label.contains("分期")
                ||label.contains("placeorder")||label.contains("submitorder")||label.contains("paynow")||label.contains("confirmpurchase");
    }
    static boolean safeTargetLabel(String label){return label!=null&&!label.isEmpty()&&label.length()<=96&&!forbidden(label);}
    private static BigDecimal money(String value) {
        need(value != null && value.matches("(?:0|[1-9][0-9]{0,7})(?:\\.[0-9]{1,2})?"), "exact observed decimal amount required");
        BigDecimal result = new BigDecimal(value); need(result.signum() > 0, "positive observed amount required"); return result;
    }
    private static long integer(Object v) { need(v instanceof Integer || v instanceof Long, "integer identity required"); return ((Number)v).longValue(); }
    private static boolean hash(Object v) { return v instanceof String && ((String)v).matches("[0-9a-f]{64}"); }
    private static boolean id(Object v) { return v instanceof String && ((String)v).matches("[0-9a-f]{32}"); }
    private static boolean uuid(Object v) { return v instanceof String && ((String)v).matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}"); }
    private static Set<String> set(String... v) { return Collections.unmodifiableSet(new TreeSet<String>(Arrays.asList(v))); }
    private static Map<String,Object> map() { return new LinkedHashMap<String,Object>(); }
    private static Map<String,Object> copy(Map<String,Object> v) { return new LinkedHashMap<String,Object>(v); }
    private static Map<String,Object> frozen(Map<String,Object> v) {
        Map<String,Object> out = map(); for (Map.Entry<String,Object> e : v.entrySet()) out.put(e.getKey(), freeze(e.getValue()));
        return Collections.unmodifiableMap(out);
    }
    private static Object freeze(Object v) {
        if (v == null || v instanceof String || v instanceof Boolean || v instanceof Integer || v instanceof Long) return v;
        if (v instanceof Map<?,?>) { Map<String,Object> x = map(); for (Map.Entry<?,?> e : ((Map<?,?>)v).entrySet()) {
            need(e.getKey() instanceof String, "string evidence key required"); x.put((String)e.getKey(), freeze(e.getValue())); } return frozen(x); }
        if (v instanceof Iterable<?>) { List<Object> x = new ArrayList<Object>(); for (Object e : (Iterable<?>)v) x.add(freeze(e)); return Collections.unmodifiableList(x); }
        throw new IllegalArgumentException("unsupported evidence value");
    }
    private static void need(boolean value, String why) { if (!value) throw new IllegalArgumentException("order preview: " + why); }
}
