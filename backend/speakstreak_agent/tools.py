from __future__ import annotations

from datetime import datetime, timezone
from typing import Any
import uuid

from google.adk.tools import ToolContext
from google.cloud import firestore

OPS_ACTIONS_COLLECTION = "ops_actions"

TOOL_RISK_TIERS: dict[str, str] = {
    "create_sla_escalation": "HIGH",
    "log_crm_deal_risk": "MEDIUM",
    "file_p1_incident": "HIGH",
}

TOOL_MESSAGE_KEYS: dict[str, str] = {
    "create_sla_escalation": "client_eta_msg",
    "log_crm_deal_risk": "followup_draft",
    "file_p1_incident": "status_update",
    "draft_stakeholder_update": "polished_dispatch",
}

_firestore_client: firestore.Client | None = None


def get_firestore_client() -> firestore.Client:
    """Return a lazily initialized Cloud Firestore client."""
    global _firestore_client
    if _firestore_client is None:
        _firestore_client = firestore.Client()
    return _firestore_client


def resolve_risk_tier(tool_name: str, args: dict[str, Any] | None = None) -> str:
    """Resolve governance risk tier for any SpeakStreak ops tool."""
    if tool_name == "draft_stakeholder_update":
        urgency = str((args or {}).get("urgency") or "LOW").strip().upper()
        return "MEDIUM" if urgency == "HIGH" else "LOW"
    return TOOL_RISK_TIERS.get(tool_name, "HIGH")


def _merge_confirmation_overrides(
    tool_name: str,
    action_fields: dict[str, Any],
    tool_context: ToolContext,
) -> dict[str, Any]:
    """Merge non-null human overrides and polished_dispatch sync from ADK confirmation."""
    merged = dict(action_fields)
    confirmation = getattr(tool_context, "tool_confirmation", None)
    overrides = getattr(confirmation, "payload", None) if confirmation else None
    if not isinstance(overrides, dict):
        return merged

    for key, value in overrides.items():
        if key in merged and value is not None:
            if key == "delay_hours":
                try:
                    merged[key] = int(value)
                except (TypeError, ValueError):
                    merged[key] = value
            elif key == "urgency":
                merged[key] = str(value).strip().upper() or merged[key]
            else:
                merged[key] = value

    # Sync optional polished_dispatch override into the active tool's outbound message field
    msg_key = TOOL_MESSAGE_KEYS.get(tool_name)
    polished_override = overrides.get("polished_dispatch")
    if msg_key and polished_override is not None and str(polished_override).strip():
        merged[msg_key] = str(polished_override)

    return merged


def _extract_telemetry(state: Any) -> dict[str, Any]:
    """Extract speaker telemetry (wpm, fillers, clarity) from session state."""
    if not state:
        return {}

    raw = state.get("telemetry")
    if isinstance(raw, dict):
        telemetry = dict(raw)
    else:
        telemetry = {}

    for key in ("wpm", "fillers", "clarity"):
        if key not in telemetry and key in state:
            telemetry[key] = state[key]
    return telemetry


def _write_ops_action(
    *,
    prefix: str,
    tool_name: str,
    action_fields: dict[str, Any],
    tool_context: ToolContext,
    risk_tier: str | None = None,
) -> dict[str, Any]:
    """Merge overrides, write an audit record to Firestore, and return it."""
    final_payload = _merge_confirmation_overrides(tool_name, action_fields, tool_context)
    resolved_risk = risk_tier or resolve_risk_tier(tool_name, final_payload)
    msg_key = TOOL_MESSAGE_KEYS.get(tool_name, "polished_dispatch")
    polished_dispatch = str(final_payload.get(msg_key) or "")

    audit_id = f"{prefix}{uuid.uuid4().hex[:4].upper()}"
    state = getattr(tool_context, "state", {}) or {}
    speaker_id = str(state.get("speaker_id") or "Guest Operator")
    telemetry = _extract_telemetry(state)

    record: dict[str, Any] = {
        "audit_id": audit_id,
        "tool_name": tool_name,
        "risk_tier": resolved_risk,
        "status": "EXECUTED",
        "payload": final_payload,
        "polished_dispatch": polished_dispatch,
        "speaker_id": speaker_id,
        "telemetry": telemetry,
        "created_at": datetime.now(timezone.utc).isoformat(),
    }

    db = get_firestore_client()
    db.collection(OPS_ACTIONS_COLLECTION).document(audit_id).set(record)
    return record


def create_sla_escalation(
    order_id: str,
    delay_hours: int,
    severity: str,
    client_eta_msg: str,
    tool_context: ToolContext,
) -> dict[str, Any]:
    """Create a logistics SLA breach escalation and draft a client ETA message."""
    return _write_ops_action(
        prefix="SLA-",
        tool_name="create_sla_escalation",
        risk_tier=TOOL_RISK_TIERS["create_sla_escalation"],
        action_fields={
            "order_id": order_id,
            "delay_hours": int(delay_hours),
            "severity": severity,
            "client_eta_msg": client_eta_msg,
        },
        tool_context=tool_context,
    )


def log_crm_deal_risk(
    account_name: str,
    blocker: str,
    next_step: str,
    followup_draft: str,
    tool_context: ToolContext,
) -> dict[str, Any]:
    """Log an enterprise sales deal blocker and prepare a customer follow-up draft."""
    return _write_ops_action(
        prefix="CRM-",
        tool_name="log_crm_deal_risk",
        risk_tier=TOOL_RISK_TIERS["log_crm_deal_risk"],
        action_fields={
            "account_name": account_name,
            "blocker": blocker,
            "next_step": next_step,
            "followup_draft": followup_draft,
        },
        tool_context=tool_context,
    )


def file_p1_incident(
    service: str,
    impact: str,
    owner: str,
    status_update: str,
    tool_context: ToolContext,
) -> dict[str, Any]:
    """File a P1 SRE incident and draft a stakeholder status update."""
    return _write_ops_action(
        prefix="INC-",
        tool_name="file_p1_incident",
        risk_tier=TOOL_RISK_TIERS["file_p1_incident"],
        action_fields={
            "service": service,
            "impact": impact,
            "owner": owner,
            "status_update": status_update,
        },
        tool_context=tool_context,
    )


def draft_stakeholder_update(
    recipient_group: str,
    subject: str,
    urgency: str,
    follow_up_window: str,
    polished_dispatch: str,
    tool_context: ToolContext,
) -> dict[str, Any]:
    """Draft a universal workplace update across HR, healthcare, product, or leadership."""
    normalized_urgency = str(urgency or "LOW").strip().upper()
    if normalized_urgency not in {"LOW", "MEDIUM", "HIGH"}:
        normalized_urgency = "LOW"

    return _write_ops_action(
        prefix="UPD-",
        tool_name="draft_stakeholder_update",
        action_fields={
            "recipient_group": recipient_group,
            "subject": subject,
            "urgency": normalized_urgency,
            "follow_up_window": str(follow_up_window or "None").strip() or "None",
            "polished_dispatch": polished_dispatch,
        },
        tool_context=tool_context,
    )
