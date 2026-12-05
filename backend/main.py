from __future__ import annotations

from typing import Any
import uuid

from fastapi import FastAPI, HTTPException, Query
from fastapi.middleware.cors import CORSMiddleware
from google.adk.runners import Runner
from google.adk.sessions import InMemorySessionService
from google.cloud import firestore
from google.genai import types
from pydantic import BaseModel, Field

from speakstreak_agent.agent import ADK_MODEL, root_agent
from speakstreak_agent.tools import (
    OPS_ACTIONS_COLLECTION,
    TOOL_RISK_TIERS,
    get_firestore_client,
)

APP_NAME = "speakstreak_ops"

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
    track: str = "LOGISTICS"
    speaker_id: str = "guest_demo"
    telemetry: dict[str, Any] = Field(default_factory=dict)


class ExecuteRequest(BaseModel):
    session_id: str
    approved: bool
    overrides: dict[str, Any] | None = None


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
    return {"status": "ok", "model": ADK_MODEL}


@app.post("/ops/propose")
async def propose_action(req: ProposeRequest) -> dict[str, Any]:
    session_id = str(uuid.uuid4())
    user_id = req.speaker_id.strip() or "guest_demo"

    await session_service.create_session(
        app_name=APP_NAME,
        user_id=user_id,
        session_id=session_id,
        state={
            "speaker_id": user_id,
            "telemetry": req.telemetry,
            "track": req.track,
        },
    )

    user_content = types.Content(
        role="user",
        parts=[
            types.Part(
                text=f"Track: {req.track}\nTranscript: {req.transcript}"
            )
        ],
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
                risk_tier = TOOL_RISK_TIERS.get(orig_name, "HIGH")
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


@app.post("/ops/execute")
async def execute_action(req: ExecuteRequest) -> dict[str, Any]:
    pending = PENDING_APPROVALS.get(req.session_id)
    if pending is None:
        raise HTTPException(
            status_code=404,
            detail=f"No pending approval found for session_id={req.session_id}",
        )

    confirmation_content = types.Content(
        role="user",
        parts=[
            types.Part(
                function_response=types.FunctionResponse(
                    id=pending["approval_id"],
                    name="adk_request_confirmation",
                    response={
                        "confirmed": req.approved,
                        "payload": req.overrides or {},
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

    audit_id = tool_result.get("audit_id")
    final_payload = tool_result.get("payload", pending["proposed_args"])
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
