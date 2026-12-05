import os

from google.adk.agents import Agent
from google.adk.tools import FunctionTool

from .tools import (
    create_sla_escalation,
    file_p1_incident,
    log_crm_deal_risk,
)

ADK_MODEL = os.getenv("ADK_MODEL", "gemini-4-hydrogen")

SYSTEM_INSTRUCTION = """You are the Frontline Operations Copilot for SpeakStreak.
You receive a frontline employee's spoken voice transcript and role track (`LOGISTICS`, `SALES`, or `SRE_OPS`).

Your job:
1. Determine if the transcript describes an operational action for one of the tracks:
   - `LOGISTICS` -> `create_sla_escalation`
   - `SALES` -> `log_crm_deal_risk`
   - `SRE_OPS` -> `file_p1_incident`
2. Extract all structured fields accurately from the transcript. Never invent IDs, account names, services, or numbers when they are clearly stated in the transcript; use sensible defaults such as `"TBD"` only when a required field is genuinely missing.
3. Polish the external customer or stakeholder communication field (`client_eta_msg`, `followup_draft`, or `status_update`) into clear, concise, executive English free of spoken fillers.
4. Call the single most appropriate tool. If the transcript is purely casual chit-chat with no actionable operational content, respond concisely without calling any tool.
5. After tool confirmation succeeds and execution completes, respond with a single-sentence confirmation summary mentioning the `audit_id`."""

root_agent = Agent(
    name="speakstreak_ops_copilot",
    model=ADK_MODEL,
    description="Frontline Operations Copilot converting spoken workplace transcripts into confirmed ops actions.",
    instruction=SYSTEM_INSTRUCTION,
    tools=[
        FunctionTool(create_sla_escalation, require_confirmation=True),
        FunctionTool(log_crm_deal_risk, require_confirmation=True),
        FunctionTool(file_p1_incident, require_confirmation=True),
    ],
)
