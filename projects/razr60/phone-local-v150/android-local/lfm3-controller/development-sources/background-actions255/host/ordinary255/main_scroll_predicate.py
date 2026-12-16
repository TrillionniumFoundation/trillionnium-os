"""Pure host admission proposal for a Hepta main-page scroll. It never dispatches input."""
import re

PKG = "org.trillionnium.hepta.local"
COMPONENT = PKG + "/.BackgroundControlActivity"
START_LABEL = "开始任务"
STOP_LABEL = "停止"
KIND = "HEPTA_MAIN_DIAGNOSTIC_SCROLL"
WINDOW_FIELDS = ("id", "display_id", "focused", "active", "title")

def need(condition, message):
    if not condition:
        raise ValueError(message)

def bounds(value):
    match = re.fullmatch(r"(-?\d+) (-?\d+) (-?\d+) (-?\d+)", str(value))
    need(match is not None, "exact raw AX bounds are required")
    value = tuple(map(int, match.groups()))
    left, top, right, bottom = value
    need(0 <= left < right <= 720 and 0 <= top < bottom <= 1280,
         "bounds exceed the verified 720x1280 owned display")
    return value

def walk(node, path=(), ancestors=()):
    need(type(node) is dict, "AX node must be an object")
    children = node.get("children", [])
    need(type(children) is list, "AX children must be a list")
    yield node, path, ancestors
    for index, child in enumerate(children):
        yield from walk(child, path + (index,), ancestors + (node,))

def exact_main_scroll(observation, state, reviewed_bounds, node_id=None):
    """Requires an independently admitted owner session and fresh complete raw AX."""
    need(type(state.get("display_id")) is int and state["display_id"] > 1,
         "physical or unknown display is forbidden")
    need(not state.get("start_attempted") and not state.get("physical_change_latched"),
         "a fresh pre-Start session with intact physical isolation is required")
    windows = observation.get("windows")
    need(type(windows) is list and bool(windows), "complete AX windows missing")
    need(all(type(w) is dict and w.get("display_id") == state["display_id"] for w in windows),
         "foreign or unknown display window")
    current = [w for w in windows if w.get("focused") is True]
    need(len(current) == 1, "exactly one focused window is required")
    window = current[0]
    need(type(window.get("id")) is int and window["id"] > 0
         and type(window.get("root")) is dict
         and window["root"].get("package") == PKG, "focused window is not Hepta")
    for other in windows:
        if other is not window:
            need(other.get("active") is False
                 and type(other.get("root")) is dict
                 and other["root"].get("visible") is False,
                 "another visible/unknown window, dialog, or IME is forbidden")
    rows = list(walk(window["root"]))
    visible = [(n, p, a) for n, p, a in rows if n.get("visible") is True]
    need(all(n.get("package") == PKG for n, _, _ in visible),
         "a visible node belongs to another package")
    need(not any(n.get("class") in ("android.widget.ListView", "android.app.Dialog")
                 for n, _, _ in visible), "settings/dialog containers are not the main page")
    roots = [(n, p, a) for n, p, a in visible
             if n.get("class") == "android.widget.ScrollView"
             and not any(x.get("class") == "android.widget.ScrollView" for x in a)]
    need(len(roots) == 1, "one unique non-nested main ScrollView is required")
    node, path, ancestors = roots[0]
    need(node.get("enabled") is True and node.get("scrollable") is True
         and node.get("bounds") == reviewed_bounds
         and (node_id is None or node.get("id") == node_id),
         "main ScrollView identity/state differs from the reviewed AX")
    left, top, right, bottom = bounds(node.get("bounds"))
    need(right-left > 96 and bottom-top > 176, "main ScrollView geometry is too small")
    controls = {}
    for label, enabled in ((START_LABEL, True), (STOP_LABEL, False)):
        matches = [(n, p) for n, p, a in visible
                   if n.get("class") == "android.widget.Button" and n.get("text") == label]
        need(len(matches) == 1, "bottom control is not unique: " + label)
        control, control_path = matches[0]
        need(control.get("enabled") is enabled and control.get("clickable") is True,
             "live start/stop controls do not prove the ordinary engine idle state")
        need(not control_path[:len(path)] == path,
             "task controls must be outside the page ScrollView")
        cb = bounds(control.get("bounds"))
        need(cb[1] >= bottom, "task controls are not in the fixed bottom area")
        controls[label] = {"path": list(control_path), "bounds": control["bounds"],
                           "enabled": enabled, "class": control["class"], "text": label}
    need(controls[START_LABEL]["path"][:-1] == controls[STOP_LABEL]["path"][:-1],
         "start and stop are not sibling fixed task controls")
    # The source also has a nested log ScrollView. Never assume that a gesture
    # inside the outer bounds is delivered to the outer scroll receiver.
    interceptors = []
    for child, child_path, _ in visible:
        if child_path == path or child_path[:len(path)] != path:
            continue
        if (child.get("clickable") is True or child.get("editable") is True
            or child.get("scrollable") is True or child.get("checkable") is True
            or child.get("class") in ("android.widget.EditText", "android.widget.Spinner",
                                     "android.widget.ScrollView", "android.widget.ListView",
                                     "android.webkit.WebView")):
            bounds(child.get("bounds"))
            interceptors.append({"path": list(child_path), "class": child.get("class"),
                                 "bounds": child["bounds"]})
    return {"kind": KIND, "window": {k: window.get(k) for k in WINDOW_FIELDS},
            "package": PKG, "class": "android.widget.ScrollView",
            "path": list(path), "id": node.get("id"), "bounds": reviewed_bounds,
            "visible": True, "enabled": True, "scrollable": True,
            "bottom_controls": controls, "gesture_interceptors": interceptors,
            "start_anchors": [
                {"path": list(p), "class": n["class"], "text": n.get("text"),
                 "bounds": n.get("bounds"), "window_id": n.get("window_id"),
                 "package": n.get("package"), "id": n.get("id")}
                for n, p, a in visible
                if p[:len(path)] == path and p != path
                and n.get("class") == "android.widget.TextView"
                and type(n.get("text")) is str and bool(n["text"])
                and n.get("enabled") is True
                and all(n.get(key) is False for key in
                        ("clickable", "editable", "scrollable", "checkable"))
                and all(parent.get("class") == "android.widget.LinearLayout"
                        and parent.get("clickable") is False
                        and parent.get("scrollable") is False
                        for parent in a[len(path)+1:])
            ],
            "external_identity_admission_required": True}

def bind_start_anchor(target, reviewed_text, reviewed_bounds):
    """Bind exactly the noninteractive TextView reviewed in the same PNG/AX."""
    need(type(reviewed_text) is str and bool(reviewed_text), "explicit reviewed anchor text required")
    matches = [a for a in target.get("start_anchors", [])
               if a.get("text") == reviewed_text and a.get("bounds") == reviewed_bounds]
    need(len(matches) == 1, "one exact reviewed noninteractive TextView anchor required")
    result = dict(target)
    result["selected_start_anchor"] = dict(matches[0])
    return result

def planned_swipe(state, target, direction, x, y, end_x, end_y):
    """Returns a reviewable argv only; this module has no phone transport."""
    need(type(state.get("display_id")) is int and state["display_id"] > 1,
         "physical display input is forbidden")
    need(type(target) is dict and target.get("kind") == KIND
         and target.get("package") == PKG and target.get("class") == "android.widget.ScrollView",
         "wrong scroll target kind")
    need(all(type(v) is int for v in (x, y, end_x, end_y)), "integer coordinates required")
    left, top, right, bottom = bounds(target.get("bounds"))
    need(x == end_x and left+24 <= x <= right-24
         and top+24 <= y <= bottom-24 and top+24 <= end_y <= bottom-24,
         "both swipe endpoints must remain inside the reviewed main viewport")
    distance = abs(end_y-y)
    need(64 <= distance <= min(480, (bottom-top-48)//2),
         "main swipe exceeds its single bounded gesture budget")
    need(direction in ("forward", "backward")
         and (end_y < y if direction == "forward" else end_y > y),
         "direction contradicts the reviewed gesture")
    anchor = target.get("selected_start_anchor")
    need(type(anchor) is dict and anchor in target.get("start_anchors", [])
         and anchor.get("package") == PKG
         and anchor.get("class") == "android.widget.TextView",
         "a bound noninteractive TextView DOWN anchor is required")
    al, at, ar, ab = bounds(anchor.get("bounds"))
    need(al+8 <= x <= ar-8 and at+8 <= y <= ab-8,
         "DOWN point must stay inside the reviewed noninteractive TextView")
    # Reject a DOWN point in an overlapping interactive or nested receiver.
    # Subsequent MOVE events belong to the original gesture; crossing a different
    # child's rectangle does not start a separate tap. The final result is still
    # inspected; zero input exit alone does not prove viewport movement.
    for child in target.get("gesture_interceptors", []):
        cl, ct, cr, cb = bounds(child.get("bounds"))
        need(not (x+12 >= cl and x-12 <= cr and y+12 >= ct and y-12 <= cb),
             "DOWN point overlaps an interactive or nested scroll child")
    return ["input", "-d", str(state["display_id"]), "swipe",
            str(x), str(y), str(end_x), str(end_y), "250"]
