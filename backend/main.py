from __future__ import annotations

import asyncio
import html
import json
import logging
import os
from typing import Any
import urllib.request
import uuid

from fastapi import FastAPI, HTTPException, Query
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import HTMLResponse, RedirectResponse
from google.adk.runners import Runner
from google.adk.sessions import InMemorySessionService
from google.cloud import firestore
from google.genai import types
from pydantic import BaseModel, Field

from speakstreak_agent.agent import root_agent
from speakstreak_agent.tools import (
    OPS_ACTIONS_COLLECTION,
    TOOL_MESSAGE_KEYS,
    get_firestore_client,
    resolve_risk_tier,
)

APP_NAME = "speakstreak_ops"
logger = logging.getLogger("speakstreak_ops")
APK_DOWNLOAD_URL = os.getenv(
    "APK_DOWNLOAD_URL",
    "https://github.com/Anirban-Chand/SpeakStreakApp/releases/latest",
).strip() or "https://github.com/Anirban-Chand/SpeakStreakApp/releases/latest"

app = FastAPI(title="SpeakStreak Action Ops Backend", version="1.0.0")
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

session_service = InMemorySessionService()
runner = Runner(
    app_name=APP_NAME,
    agent=root_agent,
    session_service=session_service,
)

PENDING_APPROVALS: dict[str, dict[str, Any]] = {}


class ProposeRequest(BaseModel):
    transcript: str
    track: str = ""
    speaker_id: str = "Guest Operator"
    telemetry: dict[str, Any] = Field(default_factory=dict)


class ExecuteRequest(BaseModel):
    session_id: str
    approved: bool
    overrides: dict[str, Any] | None = None
    polished_dispatch: str | None = None


def _send_webhook_sync(url: str, payload: dict[str, str]) -> None:
    """Best-effort blocking HTTP POST helper executed off the event loop."""
    body = json.dumps(payload).encode("utf-8")
    req = urllib.request.Request(
        url,
        data=body,
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=3) as resp:
        resp.read()


async def _dispatch_ops_webhook(
    *,
    webhook_url: str,
    audit_id: str,
    tool_name: str,
    risk_tier: str,
    speaker_id: str,
    polished_dispatch: str,
) -> None:
    """Send non-blocking Slack/Chat/Discord/n8n compatible webhook notification."""
    summary_text = (
        f"[SpeakStreak Action Ops] {audit_id} | {tool_name} ({risk_tier} RISK) "
        f"| Speaker: {speaker_id}\n"
        f"{polished_dispatch}"
    ).strip()
    try:
        await asyncio.to_thread(_send_webhook_sync, webhook_url, {"text": summary_text})
    except Exception as exc:
        logger.warning(
            "OPS_WEBHOOK_URL notification failed for audit_id=%s: %s",
            audit_id,
            exc,
        )


def _unwrap_tool_response(raw_response: Any) -> dict[str, Any]:
    """Normalize ADK FunctionResponse.response to a flat dict."""
    if not isinstance(raw_response, dict):
        return {}
    nested = raw_response.get("result")
    if isinstance(nested, dict) and "audit_id" in nested:
        return nested
    return raw_response


@app.get("/health")
async def health() -> dict[str, str]:
    return {"status": "ok"}


@app.get("/download")
async def download_apk() -> RedirectResponse:
    return RedirectResponse(url=APK_DOWNLOAD_URL, status_code=302)


@app.post("/ops/propose")
async def propose_action(req: ProposeRequest) -> dict[str, Any]:
    session_id = str(uuid.uuid4())
    user_id = req.speaker_id.strip() or "Guest Operator"
    track_hint = req.track.strip()

    await session_service.create_session(
        app_name=APP_NAME,
        user_id=user_id,
        session_id=session_id,
        state={
            "speaker_id": user_id,
            "telemetry": req.telemetry,
            "track": track_hint,
        },
    )

    prompt_text = (
        f"Track Hint: {track_hint}\nTranscript: {req.transcript}"
        if track_hint
        else f"Transcript: {req.transcript}"
    )
    user_content = types.Content(
        role="user",
        parts=[types.Part(text=prompt_text)],
    )

    text_chunks: list[str] = []
    async for event in runner.run_async(
        user_id=user_id,
        session_id=session_id,
        new_message=user_content,
    ):
        content = getattr(event, "content", None)
        parts = getattr(content, "parts", None) or []
        for part in parts:
            if getattr(part, "text", None):
                text_chunks.append(part.text)

            fn_call = getattr(part, "function_call", None)
            if fn_call and fn_call.name == "adk_request_confirmation":
                call_args = dict(fn_call.args or {})
                orig_call = call_args.get("originalFunctionCall") or {}
                orig_name = orig_call.get("name", "")
                orig_args = dict(orig_call.get("args") or {})
                tool_confirmation = call_args.get("toolConfirmation") or {}
                risk_tier = resolve_risk_tier(orig_name, orig_args)
                approval_id = fn_call.id
                invocation_id = event.invocation_id

                PENDING_APPROVALS[session_id] = {
                    "approval_id": approval_id,
                    "invocation_id": invocation_id,
                    "user_id": user_id,
                    "tool_name": orig_name,
                    "proposed_args": orig_args,
                }

                agent_note = (
                    " ".join(text_chunks).strip()
                    or tool_confirmation.get("hint")
                    or f"Proposed {orig_name} ({risk_tier} risk) awaiting confirmation."
                )
                return {
                    "status": "AWAITING_CONFIRMATION",
                    "session_id": session_id,
                    "approval_id": approval_id,
                    "tool_name": orig_name,
                    "risk_tier": risk_tier,
                    "proposed_args": orig_args,
                    "agent_note": agent_note,
                }

    final_text = " ".join(text_chunks).strip()
    return {
        "status": "NO_ACTION",
        "message": final_text or "No actionable operational request detected.",
    }


@app.post("/ops/confirm")
@app.post("/ops/execute")
async def confirm_action(req: ExecuteRequest) -> dict[str, Any]:
    pending = PENDING_APPROVALS.get(req.session_id)
    if pending is None:
        raise HTTPException(
            status_code=404,
            detail=f"No pending approval found for session_id={req.session_id}",
        )

    effective_overrides = dict(req.overrides or {})
    if req.polished_dispatch is not None:
        effective_overrides["polished_dispatch"] = req.polished_dispatch

    confirmation_content = types.Content(
        role="user",
        parts=[
            types.Part(
                function_response=types.FunctionResponse(
                    id=pending["approval_id"],
                    name="adk_request_confirmation",
                    response={
                        "confirmed": req.approved,
                        "payload": effective_overrides,
                    },
                )
            )
        ],
    )

    tool_result: dict[str, Any] = {}
    text_chunks: list[str] = []

    try:
        async for event in runner.run_async(
            user_id=pending["user_id"],
            session_id=req.session_id,
            new_message=confirmation_content,
            invocation_id=pending["invocation_id"],
        ):
            content = getattr(event, "content", None)
            parts = getattr(content, "parts", None) or []
            for part in parts:
                fn_resp = getattr(part, "function_response", None)
                if fn_resp and fn_resp.name == pending["tool_name"]:
                    tool_result = _unwrap_tool_response(fn_resp.response)
                elif getattr(part, "text", None):
                    text_chunks.append(part.text)
    finally:
        PENDING_APPROVALS.pop(req.session_id, None)

    if not req.approved:
        return {
            "status": "REJECTED",
            "tool_name": pending["tool_name"],
            "summary": "Action cancelled by operator. No backend write occurred.",
        }

    audit_id = str(tool_result.get("audit_id") or "")
    final_payload = tool_result.get("payload", pending["proposed_args"])
    resolved_risk = str(
        tool_result.get("risk_tier")
        or resolve_risk_tier(pending["tool_name"], final_payload)
    )
    msg_key = TOOL_MESSAGE_KEYS.get(pending["tool_name"], "polished_dispatch")
    polished_dispatch = str(
        tool_result.get("polished_dispatch")
        or final_payload.get(msg_key)
        or ""
    )

    webhook_url = os.getenv("OPS_WEBHOOK_URL", "").strip()
    if webhook_url:
        asyncio.create_task(
            _dispatch_ops_webhook(
                webhook_url=webhook_url,
                audit_id=audit_id,
                tool_name=pending["tool_name"],
                risk_tier=resolved_risk,
                speaker_id=pending["user_id"],
                polished_dispatch=polished_dispatch,
            )
        )

    summary = (
        " ".join(text_chunks).strip()
        or f"Executed {pending['tool_name']} with audit ID {audit_id}."
    )
    return {
        "status": tool_result.get("status", "EXECUTED"),
        "audit_id": audit_id,
        "tool_name": pending["tool_name"],
        "final_payload": final_payload,
        "summary": summary,
    }


@app.get("/ops/actions")
async def list_actions(limit: int = Query(default=25, ge=1, le=200)) -> dict[str, Any]:
    db = get_firestore_client()
    docs = (
        db.collection(OPS_ACTIONS_COLLECTION)
        .order_by("created_at", direction=firestore.Query.DESCENDING)
        .limit(limit)
        .stream()
    )
    actions = [doc.to_dict() for doc in docs]
    return {"actions": actions}


DASHBOARD_HTML = r"""<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>SpeakStreak Action Ops · Enterprise Audit Console</title>
  <style>
    :root {
      color-scheme: dark;
      --bg: #09090b;
      --surface: #111115;
      --surface-elevated: #18181f;
      --border: #27272a;
      --border-strong: #3f3f46;
      --text: #fafafa;
      --text-muted: #a1a1aa;
      --text-dim: #71717a;
      --emerald: #10b981;
      --emerald-soft: rgba(16, 185, 129, 0.14);
      --red: #f43f5e;
      --red-soft: rgba(244, 63, 94, 0.14);
      --amber: #f59e0b;
      --amber-soft: rgba(245, 158, 11, 0.14);
      --sky: #38bdf8;
      --sky-soft: rgba(56, 189, 248, 0.14);
      --violet: #a78bfa;
      --violet-soft: rgba(167, 139, 250, 0.14);
      --mono: "IBM Plex Mono", ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, "Liberation Mono", monospace;
      --sans: Inter, -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
    }

    * { box-sizing: border-box; }

    body {
      margin: 0;
      background:
        radial-gradient(1200px 500px at 15% -10%, rgba(16, 185, 129, 0.08), transparent 60%),
        radial-gradient(900px 450px at 90% -15%, rgba(56, 189, 248, 0.08), transparent 55%),
        var(--bg);
      color: var(--text);
      font-family: var(--sans);
      -webkit-font-smoothing: antialiased;
      min-height: 100vh;
    }

    .shell {
      max-width: 1360px;
      margin: 0 auto;
      padding: 24px 24px 48px;
    }

    .topbar {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      justify-content: space-between;
      gap: 16px;
      padding-bottom: 20px;
      border-bottom: 1px solid var(--border);
    }

    .brand {
      display: flex;
      align-items: center;
      gap: 14px;
    }

    .brand-mark {
      width: 40px;
      height: 40px;
      border-radius: 10px;
      background: linear-gradient(135deg, rgba(16, 185, 129, 0.25), rgba(56, 189, 248, 0.2));
      border: 1px solid rgba(16, 185, 129, 0.45);
      display: grid;
      place-items: center;
      font-family: var(--mono);
      font-weight: 800;
      font-size: 15px;
      color: var(--emerald);
      letter-spacing: 0.04em;
    }

    .brand-title {
      margin: 0;
      font-size: 20px;
      font-weight: 700;
      letter-spacing: -0.02em;
    }

    .brand-sub {
      margin: 3px 0 0;
      font-size: 13px;
      color: var(--text-muted);
    }

    .status-group {
      display: flex;
      align-items: center;
      gap: 10px;
      flex-wrap: wrap;
    }

    .live-pill {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      padding: 7px 12px;
      border-radius: 999px;
      background: var(--emerald-soft);
      border: 1px solid rgba(16, 185, 129, 0.4);
      font-family: var(--mono);
      font-size: 12px;
      font-weight: 600;
      color: #6ee7b7;
      letter-spacing: 0.02em;
    }

    .pulse-dot {
      width: 8px;
      height: 8px;
      border-radius: 50%;
      background: var(--emerald);
      box-shadow: 0 0 0 0 rgba(16, 185, 129, 0.75);
      animation: livePulse 1.8s infinite;
    }

    @keyframes livePulse {
      0% { box-shadow: 0 0 0 0 rgba(16, 185, 129, 0.75); }
      70% { box-shadow: 0 0 0 8px rgba(16, 185, 129, 0); }
      100% { box-shadow: 0 0 0 0 rgba(16, 185, 129, 0); }
    }

    .sync-meta {
      font-family: var(--mono);
      font-size: 12px;
      color: var(--text-dim);
      padding: 6px 10px;
      border-radius: 8px;
      background: var(--surface);
      border: 1px solid var(--border);
    }

    .kpi-grid {
      display: grid;
      grid-template-columns: repeat(4, minmax(0, 1fr));
      gap: 14px;
      margin-top: 20px;
    }

    @media (max-width: 980px) {
      .kpi-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
    }
    @media (max-width: 560px) {
      .kpi-grid { grid-template-columns: 1fr; }
    }

    .kpi-card {
      background: var(--surface);
      border: 1px solid var(--border);
      border-radius: 14px;
      padding: 16px 18px;
      display: flex;
      flex-direction: column;
      gap: 8px;
    }

    .kpi-card.accent-emerald {
      border-color: rgba(16, 185, 129, 0.32);
      background: linear-gradient(180deg, rgba(16, 185, 129, 0.06), var(--surface));
    }

    .kpi-card.accent-red {
      border-color: rgba(244, 63, 94, 0.32);
      background: linear-gradient(180deg, rgba(244, 63, 94, 0.05), var(--surface));
    }

    .kpi-label {
      font-size: 12px;
      font-weight: 600;
      text-transform: uppercase;
      letter-spacing: 0.06em;
      color: var(--text-muted);
    }

    .kpi-value {
      font-family: var(--mono);
      font-size: 28px;
      font-weight: 800;
      letter-spacing: -0.02em;
      color: var(--text);
      line-height: 1.1;
    }

    .kpi-value.zero-burn {
      font-size: 22px;
      color: #6ee7b7;
    }

    .kpi-sub {
      font-size: 12px;
      color: var(--text-dim);
      font-family: var(--mono);
    }

    .controls-bar {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      margin-top: 24px;
      margin-bottom: 14px;
    }

    .filter-group {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
    }

    .filter-btn {
      appearance: none;
      border: 1px solid var(--border);
      background: var(--surface);
      color: var(--text-muted);
      font-family: var(--mono);
      font-size: 12px;
      font-weight: 600;
      padding: 8px 14px;
      border-radius: 9px;
      cursor: pointer;
      transition: all 0.15s ease;
    }

    .filter-btn:hover {
      border-color: var(--border-strong);
      color: var(--text);
    }

    .filter-btn.active {
      background: var(--sky-soft);
      border-color: rgba(56, 189, 248, 0.55);
      color: #7dd3fc;
    }

    .feed-panel {
      background: var(--surface);
      border: 1px solid var(--border);
      border-radius: 16px;
      overflow: hidden;
    }

    .table-wrap {
      width: 100%;
      overflow-x: auto;
    }

    table {
      width: 100%;
      border-collapse: collapse;
      text-align: left;
      min-width: 940px;
    }

    thead th {
      padding: 13px 16px;
      font-size: 11px;
      font-weight: 700;
      text-transform: uppercase;
      letter-spacing: 0.08em;
      color: var(--text-dim);
      background: var(--surface-elevated);
      border-bottom: 1px solid var(--border);
      white-space: nowrap;
    }

    tbody tr {
      border-bottom: 1px solid var(--border);
      transition: background-color 0.2s ease;
    }

    tbody tr:last-child {
      border-bottom: none;
    }

    tbody tr:hover {
      background: rgba(255, 255, 255, 0.02);
    }

    tbody tr.flash-new {
      animation: emeraldFlash 2s ease-out forwards;
    }

    @keyframes emeraldFlash {
      0% {
        background-color: rgba(16, 185, 129, 0.34);
        box-shadow: inset 3px 0 0 var(--emerald);
      }
      55% {
        background-color: rgba(16, 185, 129, 0.14);
        box-shadow: inset 3px 0 0 var(--emerald);
      }
      100% {
        background-color: transparent;
        box-shadow: inset 0 0 0 transparent;
      }
    }

    td {
      padding: 14px 16px;
      vertical-align: top;
      font-size: 13px;
      line-height: 1.45;
    }

    .audit-badge {
      display: inline-block;
      font-family: var(--mono);
      font-size: 12px;
      font-weight: 700;
      padding: 4px 9px;
      border-radius: 7px;
      letter-spacing: 0.03em;
      white-space: nowrap;
    }

    .audit-sla {
      background: var(--red-soft);
      color: #fda4af;
      border: 1px solid rgba(244, 63, 94, 0.38);
    }

    .audit-crm {
      background: var(--amber-soft);
      color: #fcd34d;
      border: 1px solid rgba(245, 158, 11, 0.38);
    }

    .audit-inc {
      background: var(--violet-soft);
      color: #ddd6fe;
      border: 1px solid rgba(167, 139, 250, 0.38);
    }

    .audit-upd {
      background: var(--sky-soft);
      color: #93c5fd;
      border: 1px solid rgba(56, 189, 248, 0.38);
    }

    .tool-name {
      font-family: var(--mono);
      font-size: 12px;
      font-weight: 600;
      color: #7dd3fc;
      white-space: nowrap;
    }

    .risk-pill {
      display: inline-flex;
      align-items: center;
      gap: 5px;
      font-family: var(--mono);
      font-size: 11px;
      font-weight: 700;
      padding: 3px 9px;
      border-radius: 999px;
      white-space: nowrap;
    }

    .risk-high {
      background: var(--red-soft);
      color: #fda4af;
      border: 1px solid rgba(244, 63, 94, 0.45);
    }

    .risk-medium {
      background: var(--amber-soft);
      color: #fcd34d;
      border: 1px solid rgba(245, 158, 11, 0.45);
    }

    .risk-low {
      background: rgba(56, 189, 248, 0.14);
      color: #93c5fd;
      border: 1px solid rgba(56, 189, 248, 0.42);
    }

    .payload-chips {
      display: flex;
      flex-wrap: wrap;
      gap: 6px;
      margin-bottom: 6px;
    }

    .kv-chip {
      font-family: var(--mono);
      font-size: 11px;
      padding: 2px 7px;
      border-radius: 6px;
      background: var(--surface-elevated);
      border: 1px solid var(--border);
      color: var(--text-muted);
    }

    .kv-chip strong {
      color: var(--text);
      font-weight: 600;
    }

    .msg-quote {
      margin: 4px 0 0;
      padding: 7px 10px;
      border-left: 2px solid var(--emerald);
      background: rgba(16, 185, 129, 0.06);
      border-radius: 0 6px 6px 0;
      color: #e4e4e7;
      font-size: 12.5px;
    }

    .telemetry-stack {
      display: flex;
      flex-wrap: wrap;
      gap: 5px;
      min-width: 170px;
    }

    .tel-pill {
      font-family: var(--mono);
      font-size: 11px;
      padding: 3px 7px;
      border-radius: 6px;
      background: var(--surface-elevated);
      border: 1px solid var(--border);
      color: var(--text-muted);
      white-space: nowrap;
    }

    .tel-pill b {
      color: var(--text);
    }

    .time-cell {
      font-family: var(--mono);
      font-size: 12px;
      color: var(--text-muted);
      white-space: nowrap;
    }

    .speaker-sub {
      display: block;
      margin-top: 4px;
      font-size: 11px;
      color: var(--text-dim);
    }

    .empty-state {
      padding: 48px 20px;
      text-align: center;
      color: var(--text-muted);
      font-size: 14px;
    }

    .error-banner {
      display: none;
      margin-top: 14px;
      padding: 10px 14px;
      border-radius: 10px;
      background: var(--red-soft);
      border: 1px solid rgba(244, 63, 94, 0.45);
      color: #fecdd3;
      font-family: var(--mono);
      font-size: 12px;
    }

    .topbar-right {
      display: flex;
      flex-direction: column;
      align-items: flex-end;
      gap: 10px;
    }

    .apk-actions {
      display: flex;
      align-items: center;
      gap: 8px;
      flex-wrap: wrap;
      justify-content: flex-end;
    }

    .btn-apk-primary {
      display: inline-flex;
      align-items: center;
      gap: 7px;
      padding: 8px 14px;
      border-radius: 10px;
      background: #2FD6A1;
      color: #062018;
      border: 1px solid #54E3B6;
      font-size: 12px;
      font-weight: 700;
      text-decoration: none;
      cursor: pointer;
      transition: transform 0.12s ease, filter 0.15s ease;
    }

    .btn-apk-primary:hover {
      filter: brightness(1.06);
      transform: translateY(-1px);
    }

    .btn-apk-secondary {
      display: inline-flex;
      align-items: center;
      gap: 7px;
      padding: 8px 13px;
      border-radius: 10px;
      background: #121D20;
      color: #ECF4F2;
      border: 1px solid rgba(47, 214, 161, 0.42);
      font-family: var(--mono);
      font-size: 12px;
      font-weight: 600;
      text-decoration: none;
      cursor: pointer;
      transition: background 0.15s ease, border-color 0.15s ease;
    }

    .btn-apk-secondary:hover {
      background: #18262A;
      border-color: #2FD6A1;
      color: #2FD6A1;
    }

    .apk-modal-backdrop {
      position: fixed;
      inset: 0;
      z-index: 50;
      display: none;
      align-items: center;
      justify-content: center;
      padding: 16px;
      background: rgba(6, 11, 13, 0.78);
      backdrop-filter: blur(6px);
    }

    .apk-modal-backdrop.open {
      display: flex;
    }

    .apk-modal-card {
      width: 100%;
      max-width: 420px;
      background: #0A1214;
      border: 1px solid rgba(47, 214, 161, 0.36);
      border-radius: 18px;
      padding: 20px;
      box-shadow: 0 24px 60px rgba(0, 0, 0, 0.65);
      color: #ECF4F2;
    }

    .apk-modal-head {
      display: flex;
      align-items: flex-start;
      justify-content: space-between;
      gap: 12px;
      margin-bottom: 14px;
    }

    .apk-modal-eyebrow {
      font-family: var(--mono);
      font-size: 11px;
      font-weight: 700;
      color: #2FD6A1;
      letter-spacing: 0.06em;
      text-transform: uppercase;
    }

    .apk-modal-title {
      margin: 4px 0 0;
      font-size: 18px;
      font-weight: 700;
      letter-spacing: -0.02em;
    }

    .apk-modal-close {
      width: 32px;
      height: 32px;
      border-radius: 8px;
      border: 1px solid #223539;
      background: #121D20;
      color: #8CA39D;
      font-size: 16px;
      line-height: 1;
      cursor: pointer;
      display: grid;
      place-items: center;
    }

    .apk-modal-close:hover {
      color: #ECF4F2;
      border-color: rgba(47, 214, 161, 0.5);
    }

    .qr-panel {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 12px;
      background: #121D20;
      border: 1px solid #223539;
      border-radius: 14px;
      padding: 16px;
    }

    .qr-frame {
      background: #ffffff;
      padding: 10px;
      border-radius: 12px;
      display: inline-flex;
      align-items: center;
      justify-content: center;
    }

    .qr-frame img {
      display: block;
      width: 184px;
      height: 184px;
    }

    .apk-url-chip {
      width: 100%;
      padding: 8px 10px;
      border-radius: 8px;
      background: #0A1214;
      border: 1px solid #223539;
      font-family: var(--mono);
      font-size: 11px;
      color: #2FD6A1;
      text-align: center;
      word-break: break-all;
    }

    .apk-modal-actions {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 8px;
      margin-top: 14px;
    }

    .apk-modal-actions .btn-apk-primary,
    .apk-modal-actions .btn-apk-secondary {
      justify-content: center;
      width: 100%;
    }

    .apk-install-note {
      margin: 14px 0 0;
      font-family: var(--mono);
      font-size: 11px;
      line-height: 1.5;
      color: #8CA39D;
      text-align: center;
    }

    @media (max-width: 720px) {
      .shell {
        padding: 16px 14px 36px;
      }

      .topbar-right {
        width: 100%;
        align-items: flex-start;
      }

      .apk-actions {
        justify-content: flex-start;
      }

      .apk-modal-actions {
        grid-template-columns: 1fr;
      }
    }
  </style>
</head>
<body>
  <div class="shell">
    <header class="topbar">
      <div class="brand">
        <div class="brand-mark">ADK</div>
        <div>
          <h1 class="brand-title">SpeakStreak Action Ops &middot; Audit Console</h1>
          <p class="brand-sub">Human-in-the-loop governed execution log &middot; Zero raw cloud audio</p>
        </div>
      </div>

      <div class="topbar-right">
        <div class="apk-actions">
          <a class="btn-apk-primary" href="/download" target="_blank" rel="noopener">Download APK</a>
          <button type="button" class="btn-apk-secondary" id="openApkModalBtn">Scan on Phone</button>
        </div>
        <div class="status-group">
          <span class="live-pill"><span class="pulse-dot"></span>LIVE &middot; Firestore asia-south1</span>
          <span class="sync-meta" id="pollStatus">Polling 3s &middot; Initializing...</span>
        </div>
      </div>
    </header>

    <section class="kpi-grid" aria-label="Operations KPIs">
      <div class="kpi-card accent-emerald">
        <span class="kpi-label">Total Governed Actions Executed</span>
        <span class="kpi-value" id="kpiTotal">0</span>
        <span class="kpi-sub">Confirmed at ADK human gate</span>
      </div>
      <div class="kpi-card accent-red">
        <span class="kpi-label">High-Risk Escalations (HIGH)</span>
        <span class="kpi-value" id="kpiHighRisk">0</span>
        <span class="kpi-sub">SLA breaches &amp; P1 incidents</span>
      </div>
      <div class="kpi-card accent-emerald">
        <span class="kpi-label">Raw Audio Sent to Cloud</span>
        <span class="kpi-value zero-burn">0.00 MB</span>
        <span class="kpi-sub">(Native OS STT &middot; Zero Enterprise Audio)</span>
      </div>
      <div class="kpi-card accent-emerald">
        <span class="kpi-label">Voice Transport Burn</span>
        <span class="kpi-value zero-burn">&#8377;0.00</span>
        <span class="kpi-sub">(Zero-Burn Architecture)</span>
      </div>
    </section>

    <div class="error-banner" id="errorBanner"></div>

    <div class="controls-bar">
      <div class="filter-group" id="filterBar">
        <button class="filter-btn active" data-filter="ALL">ALL</button>
        <button class="filter-btn" data-filter="LOGISTICS">LOGISTICS / SLA</button>
        <button class="filter-btn" data-filter="SALES">SALES / CRM</button>
        <button class="filter-btn" data-filter="SRE">SRE / P1</button>
        <button class="filter-btn" data-filter="GENERAL">GENERAL / UPDATE</button>
      </div>
      <span class="sync-meta" id="visibleCount">Showing 0 actions</span>
    </div>

    <section class="feed-panel">
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Audit ID</th>
              <th>Tool</th>
              <th>Risk Tier</th>
              <th>Governed Payload &amp; Polished Dispatch</th>
              <th>Speaker Telemetry</th>
              <th>Timestamp</th>
            </tr>
          </thead>
          <tbody id="auditTableBody">
            <tr>
              <td colspan="6" class="empty-state">Loading governed actions from Firestore...</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>

  <div class="apk-modal-backdrop" id="apkInstallModal" role="dialog" aria-modal="true" aria-labelledby="apkModalTitle" aria-hidden="true">
    <div class="apk-modal-card">
      <div class="apk-modal-head">
        <div>
          <span class="apk-modal-eyebrow">SPEAKSTREAK ANDROID &middot; v1.0-DEMO</span>
          <h2 class="apk-modal-title" id="apkModalTitle">Install SpeakStreak on Phone</h2>
        </div>
        <button type="button" class="apk-modal-close" id="closeApkModalBtn" aria-label="Close modal">&times;</button>
      </div>

      <div class="qr-panel">
        <div class="qr-frame" id="apkQrFrame">
          <img id="apkQrImg" alt="QR code to download SpeakStreak Android APK" onerror="this.closest('.qr-frame').style.display='none'" />
        </div>
        <div class="apk-url-chip" id="apkShortUrlText">/download</div>
      </div>

      <div class="apk-modal-actions">
        <button type="button" class="btn-apk-secondary" id="copyApkLinkBtn">Copy Link</button>
        <a class="btn-apk-primary" href="__APK_DOWNLOAD_URL__" target="_blank" rel="noopener">Open Release Page</a>
      </div>

      <p class="apk-install-note">
        Android 10+ &middot; Enable &#39;Install unknown apps&#39; if prompted<br />
        All Practice lessons &amp; Action Ops connectors unlocked for review.
      </p>
    </div>
  </div>

  <script>
    (function () {
      const MESSAGE_KEYS = new Set(["client_eta_msg", "followup_draft", "status_update", "polished_dispatch"]);
      let activeFilter = "ALL";
      let latestActions = [];
      let initialLoadDone = false;
      const seenAuditIds = new Set();
      const flashingUntil = new Map();

      const tbody = document.getElementById("auditTableBody");
      const kpiTotal = document.getElementById("kpiTotal");
      const kpiHighRisk = document.getElementById("kpiHighRisk");
      const pollStatus = document.getElementById("pollStatus");
      const visibleCount = document.getElementById("visibleCount");
      const errorBanner = document.getElementById("errorBanner");

      function escapeHtml(value) {
        return String(value == null ? "" : value)
          .replace(/&/g, "&amp;")
          .replace(/</g, "&lt;")
          .replace(/>/g, "&gt;")
          .replace(/"/g, "&quot;")
          .replace(/'/g, "&#39;");
      }

      function relativeTime(isoString) {
        if (!isoString) return "—";
        const parsed = Date.parse(isoString);
        if (Number.isNaN(parsed)) return escapeHtml(isoString);
        const diffSec = Math.max(0, Math.floor((Date.now() - parsed) / 1000));
        if (diffSec < 5) return "just now";
        if (diffSec < 60) return diffSec + "s ago";
        const diffMin = Math.floor(diffSec / 60);
        if (diffMin < 60) return diffMin + "m ago";
        const diffHr = Math.floor(diffMin / 60);
        if (diffHr < 24) return diffHr + "h ago";
        return Math.floor(diffHr / 24) + "d ago";
      }

      function matchesFilter(action) {
        if (activeFilter === "ALL") return true;
        const id = String(action.audit_id || "").toUpperCase();
        const tool = String(action.tool_name || "");
        if (activeFilter === "LOGISTICS") {
          return id.startsWith("SLA-") || tool === "create_sla_escalation";
        }
        if (activeFilter === "SALES") {
          return id.startsWith("CRM-") || tool === "log_crm_deal_risk";
        }
        if (activeFilter === "SRE") {
          return id.startsWith("INC-") || tool === "file_p1_incident";
        }
        if (activeFilter === "GENERAL") {
          return id.startsWith("UPD-") || tool === "draft_stakeholder_update";
        }
        return true;
      }

      function badgeClassForAuditId(auditId) {
        const id = String(auditId || "").toUpperCase();
        if (id.startsWith("CRM-")) return "audit-badge audit-crm";
        if (id.startsWith("INC-")) return "audit-badge audit-inc";
        if (id.startsWith("UPD-")) return "audit-badge audit-upd";
        return "audit-badge audit-sla";
      }

      function renderPayloadCell(action) {
        const payload = action && action.payload ? action.payload : {};
        const topDispatch = action && action.polished_dispatch ? String(action.polished_dispatch) : "";
        const entries = Object.entries(payload);
        if (entries.length === 0 && !topDispatch) {
          return '<span class="time-cell">—</span>';
        }
        const chips = [];
        const messages = [];
        const seenMessages = new Set();
        if (topDispatch) {
          messages.push('<div class="msg-quote">' + escapeHtml(topDispatch) + "</div>");
          seenMessages.add(topDispatch);
        }
        for (const [k, v] of entries) {
          if (MESSAGE_KEYS.has(k)) {
            const msgText = String(v == null ? "" : v);
            if (msgText && !seenMessages.has(msgText)) {
              messages.push('<div class="msg-quote">' + escapeHtml(msgText) + "</div>");
              seenMessages.add(msgText);
            }
          } else {
            chips.push(
              '<span class="kv-chip">' +
                escapeHtml(k) +
                ": <strong>" +
                escapeHtml(v) +
                "</strong></span>"
            );
          }
        }
        return (
          (chips.length ? '<div class="payload-chips">' + chips.join("") + "</div>" : "") +
          messages.join("")
        );
      }

      function renderTelemetryCell(telemetry) {
        const t = telemetry || {};
        const wpm = t.wpm !== undefined && t.wpm !== null ? t.wpm : "—";
        const fillers = t.fillers !== undefined && t.fillers !== null ? t.fillers : "—";
        const clarity = t.clarity !== undefined && t.clarity !== null ? t.clarity : "—";
        return (
          '<div class="telemetry-stack">' +
            '<span class="tel-pill">WPM <b>' + escapeHtml(wpm) + "</b></span>" +
            '<span class="tel-pill">Fillers <b>' + escapeHtml(fillers) + "</b></span>" +
            '<span class="tel-pill">Clarity <b>' + escapeHtml(clarity) + "</b></span>" +
          "</div>"
        );
      }

      function render() {
        const executedCount = latestActions.filter(
          (a) => String(a.status || "EXECUTED").toUpperCase() === "EXECUTED"
        ).length;
        const highRiskCount = latestActions.filter(
          (a) => String(a.risk_tier || "").toUpperCase() === "HIGH"
        ).length;

        kpiTotal.textContent = String(executedCount);
        kpiHighRisk.textContent = String(highRiskCount);

        const filtered = latestActions.filter(matchesFilter);
        visibleCount.textContent =
          "Showing " + filtered.length + " of " + latestActions.length + " actions";

        if (filtered.length === 0) {
          tbody.innerHTML =
            '<tr><td colspan="6" class="empty-state">No governed actions match this filter yet.</td></tr>';
          return;
        }

        const now = Date.now();
        tbody.innerHTML = filtered
          .map((action) => {
            const auditId = String(action.audit_id || "—");
            const isFlashing = (flashingUntil.get(auditId) || 0) > now;
            const riskTier = String(action.risk_tier || "MEDIUM").toUpperCase();
            const riskClass = riskTier === "HIGH"
              ? "risk-pill risk-high"
              : riskTier === "LOW"
                ? "risk-pill risk-low"
                : "risk-pill risk-medium";
            const createdRaw = String(action.created_at || "");
            const speaker = String(action.speaker_id || "Guest Operator");

            return (
              '<tr class="' + (isFlashing ? "flash-new" : "") + '">' +
                '<td><span class="' + badgeClassForAuditId(auditId) + '">' + escapeHtml(auditId) + "</span></td>" +
                '<td><span class="tool-name">' + escapeHtml(action.tool_name || "—") + "</span></td>" +
                '<td><span class="' + riskClass + '">' + escapeHtml(riskTier) + "</span></td>" +
                "<td>" + renderPayloadCell(action) + "</td>" +
                "<td>" + renderTelemetryCell(action.telemetry) + "</td>" +
                '<td class="time-cell" title="' + escapeHtml(createdRaw) + '">' +
                  escapeHtml(relativeTime(createdRaw)) +
                  '<span class="speaker-sub">' + escapeHtml(speaker) + "</span>" +
                "</td>" +
              "</tr>"
            );
          })
          .join("");
      }

      async function pollActions() {
        try {
          const resp = await fetch("/ops/actions?limit=25", { cache: "no-store" });
          if (!resp.ok) {
            throw new Error("HTTP " + resp.status);
          }
          const data = await resp.json();
          const actions = Array.isArray(data.actions) ? data.actions : [];

          if (!initialLoadDone) {
            for (const item of actions) {
              if (item && item.audit_id) seenAuditIds.add(item.audit_id);
            }
            initialLoadDone = true;
          } else {
            const flashExpiry = Date.now() + 2100;
            for (const item of actions) {
              const id = item && item.audit_id;
              if (id && !seenAuditIds.has(id)) {
                seenAuditIds.add(id);
                flashingUntil.set(id, flashExpiry);
              }
            }
          }

          latestActions = actions;
          errorBanner.style.display = "none";
          pollStatus.textContent =
            "Polling 3s · Synced " + new Date().toLocaleTimeString();
          render();
        } catch (err) {
          errorBanner.textContent =
            "Dashboard sync warning: " + (err && err.message ? err.message : "Failed to poll /ops/actions");
          errorBanner.style.display = "block";
          pollStatus.textContent = "Polling 3s · Retrying...";
        }
      }

      document.getElementById("filterBar").addEventListener("click", (event) => {
        const btn = event.target.closest("button[data-filter]");
        if (!btn) return;
        activeFilter = btn.getAttribute("data-filter") || "ALL";
        for (const el of document.querySelectorAll(".filter-btn")) {
          el.classList.toggle("active", el === btn);
        }
        render();
      });

      pollActions();
      setInterval(pollActions, 3000);

      // Judge Android APK install modal
      const apkModal = document.getElementById("apkInstallModal");
      const openModalBtn = document.getElementById("openApkModalBtn");
      const closeModalBtn = document.getElementById("closeApkModalBtn");
      const copyApkBtn = document.getElementById("copyApkLinkBtn");
      const qrImg = document.getElementById("apkQrImg");
      const qrUrlText = document.getElementById("apkShortUrlText");
      const shortDownloadUrl = window.location.origin + "/download";

      if (qrUrlText) {
        qrUrlText.textContent = shortDownloadUrl;
      }
      if (qrImg) {
        qrImg.src = "https://api.qrserver.com/v1/create-qr-code/?size=200x200&data=" + encodeURIComponent(shortDownloadUrl);
      }

      function setModalOpen(open) {
        if (!apkModal) return;
        apkModal.classList.toggle("open", open);
        apkModal.setAttribute("aria-hidden", open ? "false" : "true");
        if (open && closeModalBtn) {
          closeModalBtn.focus();
        }
      }

      if (openModalBtn) {
        openModalBtn.addEventListener("click", () => setModalOpen(true));
      }
      if (closeModalBtn) {
        closeModalBtn.addEventListener("click", () => setModalOpen(false));
      }
      if (apkModal) {
        apkModal.addEventListener("click", (event) => {
          if (event.target === apkModal) setModalOpen(false);
        });
      }
      document.addEventListener("keydown", (event) => {
        if (event.key === "Escape" && apkModal && apkModal.classList.contains("open")) {
          setModalOpen(false);
        }
      });

      if (copyApkBtn) {
        copyApkBtn.addEventListener("click", async () => {
          const prevLabel = copyApkBtn.textContent;
          try {
            if (navigator.clipboard && navigator.clipboard.writeText) {
              await navigator.clipboard.writeText(shortDownloadUrl);
            } else {
              const tempInput = document.createElement("input");
              tempInput.value = shortDownloadUrl;
              document.body.appendChild(tempInput);
              tempInput.select();
              document.execCommand("copy");
              document.body.removeChild(tempInput);
            }
            copyApkBtn.textContent = "Copied!";
          } catch (_) {
            copyApkBtn.textContent = "Copy failed";
          }
          setTimeout(() => {
            copyApkBtn.textContent = prevLabel;
          }, 1800);
        });
      }
    })();
  </script>
</body>
</html>
"""


@app.get("/dashboard", response_class=HTMLResponse)
async def ops_dashboard() -> HTMLResponse:
    rendered_html = DASHBOARD_HTML.replace(
        "__APK_DOWNLOAD_URL__",
        html.escape(APK_DOWNLOAD_URL, quote=True),
    )
    return HTMLResponse(content=rendered_html)
