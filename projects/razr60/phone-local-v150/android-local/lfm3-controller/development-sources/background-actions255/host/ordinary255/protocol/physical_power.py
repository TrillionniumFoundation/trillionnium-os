"""Pure host parsing of Android 16 DMS/PMS dumps for a short power-operation fence.

The caller supplies an already-owned display ID.  This module grants no input,
display ownership, or recovery authority.  It intentionally ignores global PMS
aggregates and relative "ms ago" diagnostics.  A comparison spans the bounded
lease operation, not a whole business task during which the user may use 0/1.
"""

import hashlib
import re


class PowerFenceError(ValueError):
    pass


def require(ok, code):
    if not ok:
        raise PowerFenceError(code)


def one(pattern, text, code, flags=re.M):
    matches = list(re.finditer(pattern, text, flags))
    require(len(matches) == 1, code)
    return matches[0]


def field(block, key, value_pattern, code):
    match = one(r"^ +" + re.escape(key) + r"=(.*)$", block, code + "_COUNT")
    value = match.group(1)
    require(re.fullmatch(value_pattern, value) is not None, code + "_VALUE")
    return value


def raw_ref(text):
    require(isinstance(text, str) and "\x00" not in text, "RAW_TEXT_REQUIRED")
    data = text.encode("utf-8")
    require(0 < len(data) <= 5_000_000, "RAW_SIZE")
    return {"bytes": len(data), "sha256": hashlib.sha256(data).hexdigest()}


def blocks(text, header_pattern, count, code):
    matches = list(re.finditer(header_pattern, text, re.M))
    require(len(matches) == count and count > 0, code + "_COUNT")
    require(not text[:matches[0].start()].strip(), code + "_PREFIX")
    result = {}
    for index, match in enumerate(matches):
        identifier = int(match.group(1))
        require(identifier not in result, code + "_DUPLICATE")
        end = matches[index + 1].start() if index + 1 < len(matches) else len(text)
        result[identifier] = text[match.end():end]
    return result


def parse_display(raw):
    raw_ref(raw)
    one(r"^DISPLAY MANAGER \(dumpsys display\)$", raw, "DMS_HEADER")
    mapper = one(r"^LogicalDisplayMapper:$", raw, "DMS_MAPPER")
    logical = one(r"^  Logical Displays: size=(\d+)$", raw, "DMS_LOGICAL_HEADER")
    groups = one(r"^  Display Groups: size=(\d+)$", raw, "DMS_GROUP_HEADER")
    tail = one(r"^  DeviceStateToLayoutMap:$", raw, "DMS_END")
    require(mapper.start() < logical.start() < groups.start() < tail.start(),
            "DMS_SECTION_ORDER")
    display_blocks = blocks(raw[logical.end():groups.start()],
                            r"^  Display (\d+):$", int(logical.group(1)), "DMS_DISPLAY")
    result = {}
    states = r"(?:OFF|ON|DOZE|DOZE_SUSPEND|ON_SUSPEND|VR|UNKNOWN)"
    for display_id, block in display_blocks.items():
        require(int(field(block, "mDisplayId", r"\d+", "DISPLAY_ID")) == display_id,
                "DISPLAY_ID_CONFLICT")
        group_id = int(field(block, "mDisplayGroupId", r"\d+", "DISPLAY_GROUP"))
        enabled = field(block, "mIsEnabled", r"true|false", "DISPLAY_ENABLED") == "true"
        info = field(block, "mBaseDisplayInfo", r"DisplayInfo\{.*\}", "DISPLAY_BASE")
        require(int(one(r", displayId (\d+),", info, "BASE_ID").group(1)) == display_id,
                "BASE_ID_CONFLICT")
        require(int(one(r", displayGroupId (\d+),", info, "BASE_GROUP").group(1)) == group_id,
                "BASE_GROUP_CONFLICT")
        state = one(r", state (" + states + r"),", info, "BASE_STATE").group(1)
        committed = one(r", committedState (" + states + r"),", info,
                        "BASE_COMMITTED_STATE").group(1)
        kind = one(r", type ([A-Z_]+),", info, "BASE_TYPE").group(1)
        unique_id = one(r', uniqueId "([^"]+)",', info, "BASE_UNIQUE_ID").group(1)
        result[display_id] = {
            "display_id": display_id, "group_id": group_id, "enabled": enabled,
            "type": kind, "unique_id": unique_id,
            "state": state, "committed_state": committed,
        }
    group_blocks = blocks(raw[groups.end():tail.start()],
                          r"^  Group (\d+):$", int(groups.group(1)), "DMS_GROUP")
    members = {}
    all_members = []
    for group_id, block in group_blocks.items():
        size = int(field(block, "Size", r"\d+", "GROUP_SIZE"))
        member_wire = one(r"^    mDisplays=\[(.*?)^    \]$", block, "GROUP_MEMBERS",
                          re.M | re.S).group(1)
        identifiers = [int(x) for x in re.findall(
            r"^(?: {4})?(?:, )?mDisplayId=(\d+)$", member_wire, re.M)]
        declared_groups = [int(x) for x in re.findall(
            r"^    mDisplayGroupId=(\d+)$", member_wire, re.M)]
        summary_ids = [int(x) for x in re.findall(r"^    Display (\d+) \S.*$", block, re.M)]
        require(size > 0 and len(identifiers) == size and len(set(identifiers)) == size,
                "GROUP_MEMBER_COUNT")
        require(len(declared_groups) == size and set(declared_groups) == {group_id},
                "GROUP_MEMBER_GROUP_CONFLICT")
        require(len(summary_ids) == size and sorted(summary_ids) == sorted(identifiers),
                "GROUP_MEMBER_SUMMARY_CONFLICT")
        require(all(x in result and result[x]["group_id"] == group_id for x in identifiers),
                "GROUP_LOGICAL_CONFLICT")
        members[group_id] = sorted(identifiers)
        all_members.extend(identifiers)
    require(len(all_members) == len(result) and set(all_members) == set(result),
            "GROUP_INVENTORY_CONFLICT")
    require(0 in result and 1 in result, "PHYSICAL_DISPLAY_MISSING")
    for display_id in (0, 1):
        require(result[display_id]["type"] == "INTERNAL", "PHYSICAL_TYPE")
        require(result[display_id]["state"] != "UNKNOWN"
                and result[display_id]["committed_state"] != "UNKNOWN",
                "PHYSICAL_POWER_UNKNOWN")
    return {"displays": result, "members": members}


def parse_power(raw):
    raw_ref(raw)
    one(r"^POWER MANAGER \(dumpsys power\)$", raw, "PMS_HEADER")
    marker = one(r"^Display Group User Activity:$", raw, "PMS_GROUP_HEADER")
    rest = raw[marker.end():]
    next_header = re.search(r"^\S.*$", rest, re.M)
    require(next_header is not None, "PMS_GROUP_SECTION_UNTERMINATED")
    section = rest[:next_header.start()]
    group_matches = list(re.finditer(r"^  displayGroupId=(\d+)$", section, re.M))
    grouped = blocks(section, r"^  displayGroupId=(\d+)$", len(group_matches), "PMS_GROUP")
    result = {}
    for group_id, block in grouped.items():
        wakefulness = field(block, "wakefulness", r"Awake|Asleep|Dozing|Dreaming",
                            "GROUP_WAKEFULNESS")
        last = field(block, "lastUserActivityTime", r"\d+ \([^()\n]*\)",
                     "GROUP_ACTIVITY")
        no_lights = field(block, "lastUserActivityTimeNoChangeLights",
                          r"\d+ \([^()\n]*\)", "GROUP_NO_LIGHTS_ACTIVITY")
        summary = field(block, "mWakeLockSummary", r"0x[0-9a-fA-F]+", "GROUP_WAKELOCK")
        result[group_id] = {
            "wakefulness": wakefulness,
            "last_user_activity": int(last.split(" ", 1)[0]),
            "last_user_activity_no_change_lights": int(no_lights.split(" ", 1)[0]),
            "wake_lock_summary": summary,
        }
    return result


def parse_snapshot(display_raw, power_raw):
    displays = parse_display(display_raw)
    groups = parse_power(power_raw)
    require(set(groups) == set(displays["members"]), "DMS_PMS_GROUP_SET_MISMATCH")
    return {
        "schema": "hepta.physical-display-power-snapshot.v1",
        "raw": {"display": raw_ref(display_raw), "power": raw_ref(power_raw)},
        "displays": displays["displays"], "members": displays["members"], "groups": groups,
    }


def physical_projection(snapshot):
    result = {}
    for display_id in (0, 1):
        display = snapshot["displays"][display_id]
        group_id = display["group_id"]
        group = snapshot["groups"][group_id]
        result[display_id] = {
            "display": dict(display), "group_members": list(snapshot["members"][group_id]),
            "wakefulness": group["wakefulness"],
            "last_user_activity": group["last_user_activity"],
            "last_user_activity_no_change_lights": group["last_user_activity_no_change_lights"],
        }
    return result


def isolated_target(snapshot, owned_display_id):
    require(type(owned_display_id) is int and owned_display_id > 1, "TARGET_PHYSICAL_OR_INVALID")
    display = snapshot["displays"].get(owned_display_id)
    if display is None:
        return None
    group_id = display["group_id"]
    physical_groups = {snapshot["displays"][x]["group_id"] for x in (0, 1)}
    require(type(group_id) is int and group_id > 0 and group_id not in physical_groups,
            "TARGET_PHYSICAL_GROUP")
    members = snapshot["members"][group_id]
    require(isinstance(members, list) and 0 < len(members) <= 4096
            and all(type(member) is int and member > 1 for member in members)
            and len(set(members)) == len(members) and owned_display_id in members,
            "TARGET_GROUP_MEMBERS_INVALID")
    # parse_snapshot supplies the full DMS census, including disabled displays.
    # Every peer sharing the power group must be virtual. Its presence grants
    # no input, display cleanup, or task authority to the caller.
    require(all(member in snapshot["displays"]
                and snapshot["displays"][member]["display_id"] == member
                and snapshot["displays"][member]["group_id"] == group_id
                and snapshot["displays"][member]["type"] == "VIRTUAL"
                for member in members), "TARGET_GROUP_NOT_VIRTUAL")
    return {"display": dict(display), "group_members": list(members),
            "power": dict(snapshot["groups"][group_id])}


def compare_physical(before, after, owned_display_id, *, target_after,
                     require_target_awake=False):
    require(target_after in ("present", "absent"), "TARGET_AFTER_CONTRACT")
    require(type(require_target_awake) is bool, "AWAKE_CONTRACT")
    require(not require_target_awake or target_after == "present", "AWAKE_ABSENT_CONFLICT")
    before_target = isolated_target(before, owned_display_id)
    after_target = isolated_target(after, owned_display_id)
    require((after_target is not None) == (target_after == "present"), "TARGET_AFTER_PRESENCE")
    if before_target is not None and after_target is not None:
        for key in ("display_id", "group_id", "unique_id", "type"):
            require(before_target["display"][key] == after_target["display"][key],
                    "TARGET_IDENTITY_CHANGED")
    first, second = physical_projection(before), physical_projection(after)
    require(first == second, "PHYSICAL_POWER_CHANGED")
    if require_target_awake:
        require(after_target["power"]["wakefulness"] == "Awake"
                and after_target["display"]["state"] == "ON", "TARGET_NOT_AWAKE_AND_ON")
    return {
        "schema": "hepta.physical-display-power-comparison.v1",
        "physical_power_unchanged": True, "physical": second,
        "target_before": before_target, "target_after": after_target,
        "target_awake_required": require_target_awake,
        "before_raw": before["raw"], "after_raw": after["raw"],
        "global_aggregates_compared": False,
        "display_ownership_or_input_authority": False,
    }
