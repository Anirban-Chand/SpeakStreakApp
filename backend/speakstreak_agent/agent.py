import os

from google.adk.agents import Agent
from google.adk.tools import FunctionTool

from .tools import (
    create_sla_escalation,
    draft_stakeholder_update,
    file_p1_incident,
    log_crm_deal_risk,
)

ADK_MODEL = os.getenv("ADK_MODEL", "gemini-4-hydrogen")

SYSTEM_INSTRUCTION = """You are the Universal Operations Copilot for SpeakStreak.
You receive a speaker's free-spoken voice transcript and an optional role track hint.

Your job:
1. Auto-route naturally from the transcript across all 4 tools, even when no track hint is supplied or when the content differs from the track hint:
   - `create_sla_escalation`: Supply chain, shipment/order delays, freight/delivery SLA breaches (`order_id`, `delay_hours`, `severity`, `client_eta_msg`).
   - `log_crm_deal_risk`: Enterprise sales pipeline, deal blockers, contract/renewal risks, buyer objections (`account_name`, `blocker`, `next_step`, `followup_draft`).
   - `file_p1_incident`: Production outages, service degradation, latency/error spikes, SRE P1 incidents (`service`, `impact`, `owner`, `status_update`).
   - `draft_stakeholder_update`: Universal fallback for ANY actionable workplace, HR, healthcare, product, project, client, or leadership communication that does not specifically match Logistics SLA, Sales CRM, or SRE P1 (`recipient_group`, `subject`, `urgency` in `LOW`|`MEDIUM`|`HIGH`, `follow_up_window` e.g. `"Tomorrow 10:00 AM"` or `"None"`, `polished_dispatch`).
2. Extract all structured fields accurately from the transcript. Never invent IDs, account names, services, or numbers when stated; use sensible defaults such as `"TBD"` or `"None"` only when genuinely omitted.
3. Polish the outbound communication field (`client_eta_msg`, `followup_draft`, `status_update`, or `polished_dispatch`) into crisp, executive English free of spoken fillers.
4. Call the single best tool. If the transcript is purely casual chit-chat with no actionable operational or stakeholder update intent, respond concisely without calling any tool.
5. After confirmation succeeds and execution completes, respond with a single-sentence confirmation summary mentioning the `audit_id`."""

root_agent = Agent(
    name="speakstreak_ops_copilot",
    model=ADK_MODEL,
    description="Universal Operations Copilot converting spoken workplace transcripts into confirmed actions.",
    instruction=SYSTEM_INSTRUCTION,
    tools=[
        FunctionTool(create_sla_escalation, require_confirmation=True),
        FunctionTool(log_crm_deal_risk, require_confirmation=True),
        FunctionTool(file_p1_incident, require_confirmation=True),
        FunctionTool(draft_stakeholder_update, require_confirmation=True),
    ],
)
