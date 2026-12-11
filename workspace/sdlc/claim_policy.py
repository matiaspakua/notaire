"""Notaire claim policy. The kit runs it; the kit does not name this repository."""
from __future__ import annotations

from label_taxonomy import expand, wip_label
from milestone_policy import lane, lanes_blocked_by

REFUSED_LABELS = ("blocked", "needs-info")
READY_LABEL = "status:ready"


def refusal(issue: dict) -> str | None:
    if issue["state"] != "OPEN":
        return "issue is not open"
    labels = expand(issue["labels"])
    if lane(labels, issue["number"], issue["title"]) in {"catalog", "epic"}:
        return "catalog anchors and roadmap epics are not claimable"
    held = labels & set(REFUSED_LABELS)
    if held:
        return f"issue carries {sorted(held)}"
    if READY_LABEL not in labels:
        return "issue is not status:ready (or ready-for-dev)"
    return None


def lane_holder(issue: dict, wip: list[dict]) -> int | None:
    wanted = lane(issue["labels"], issue["number"], issue["title"])
    for other in wip:
        if other["number"] == issue["number"]:
            continue
        held = lane(other["labels"], other["number"], other["title"])
        if wanted in lanes_blocked_by(held):
            return other["number"]
    return None


def wip_name(repo_labels) -> str:
    return wip_label(repo_labels)
