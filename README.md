# SpeakStreak — Executive Communication Coach & Action Ops Cockpit

> **"Practice the meetings you dread, then run them for real in Action Ops."**

**SpeakStreak** is a native Android app (Kotlin, Jetpack Compose, Material 3, `minSdk 33`) paired with a Google ADK Cloud Run backend. Early-to-mid-career professionals build crisp 60-second delivery habits in **Practice**, then switch directly into **Action Ops** to speak real workplace escalations and stakeholder updates through a governed Human-in-the-Loop dispatch workflow.

* **Live Audit Console (`/dashboard`):** https://speakstreak-ops-agent-164394914797.asia-south1.run.app/dashboard
* **Release Build (`v1.0-demo`):** Download the signed APK from the **`v1.0-demo`** GitHub Release (`UNLOCK_ALL_LESSONS_FOR_DEMO = true` unlocks all 4 lessons across every track out of the box).
* **90-Second Demo Video:** http://youtu.be/g2dh36VlGVg

---

## Core Product Features

### 1. Practice Room — Dual Progression Layouts (`Workday` + `Room scale`)
Switch cleanly between two synchronized single-path layouts from Practice Home:
* **Workday Timeline (`09:00` → `17:00`):** Maps the active track's 4 lessons onto daily workplace checkpoints (`09:00 Stand-up`, `11:30 Stakeholder Sync`, `14:30 Voice Drill`, and `17:00 Final BOSS` Obsidian Milestone Card) with a live `NOW` indicator and a pinned tactile **`Start:`** keycap dock.
* **Room Scale (`RoomSizePathList`):** Visualizes escalating stakes from **Desk** (`2` dots), **Huddle** (`6` dots), and **Meeting room** (`15` dots, audio checkpoint), up to **Boardroom** (Obsidian Milestone Card, senior leadership challenge).

### 2. Six Role Tracks, 6 Chirp 3 HD `en-IN` Personas & Isolated Per-Path Progress
* **6 Career Tracks & Paired Characters:** Sales (`Kabir & Naina`), HR (`Ananya & Kabir`), Finance (`Rohan & Naina`), Healthcare (`Ananya & Rohan`), Ops (`Arjun & Tara`), and Tech (`Tara & Arjun`), featuring bundled 3D studio-matted portraits (`res/drawable-nodpi/`) and Chirp 3 HD `en-IN` voice prompts (`res/raw/`) with `en-IN` `TextToSpeech` fallback.
* **Isolated Per-Path XP & Enrollment:** Dedicated `Switch / Enroll` bottom sheet tracks enrolled paths, per-path lesson progress (`X of 4`), and path-scoped XP displayed in the top bar without bleeding totals across tracks.
* **Two-Room Visual System:** Calibrated **Sage Daylight** (`#E3EEE6` / `#F6FBF7` / `#0B6B4F`) and **Obsidian Command** (`#0A1214` / `#121D20` / `#2FD6A1`) palettes using **Plus Jakarta Sans** UI typography and **IBM Plex Mono** for telemetry metrics and Action Ops payloads.
* **Profile & Metrics Trend Graph:** Operator identity (`speaker_id`), character audio toggle, theme preference, enrolled path overview, and multi-session trend chart (`WPM`, `Fillers`, `Long Pauses`, `Clarity`).

---

## Audio Privacy Specification

**Native OS STT · Zero Enterprise Cloud Audio**

* Speech is captured and transcribed via Android's native `SpeechRecognizer` (`en-IN`), and deterministic pacing analytics (`TelemetryEngine`: WPM, filler counts, longest hesitation pause) are computed strictly on-device.
* Only compact text transcripts and numeric delivery telemetry are sent downstream: **`0.00 MB` audio stored in cloud, `₹0.00` LLM audio transport burn**.

---

## Enterprise Architecture (`Practice` + `Action Ops`)

```text
[ Android Mic (en-IN) ]
          │
          ▼
[ Native OS SpeechRecognizer ] ──► On-device capture (0.00 MB audio in cloud)
          │
          ├──► PRACTICE MODE
          │      └─► TelemetryEngine (on-device WPM, fillers, pauses)
          │           └─► Firebase AI Logic + App Check (Structured Coaching Debrief)
          │
          └──► ACTION OPS MODE
                 └─► Cloud Run Google ADK Agent (POST /ops/propose)
                      ├─ create_sla_escalation
                      ├─ log_crm_deal_risk
                      ├─ file_p1_incident
                      └─ draft_stakeholder_update
                           │
                           ▼ (Human-in-the-Loop Gate: editable fields + polished_dispatch)
                      [ POST /ops/confirm ]
                           ├─► Firestore (asia-south1, ops_actions)
                           ├─► Optional Outgoing Webhook (OPS_WEBHOOK_URL)
                           ├─► Live Web Audit Console (/dashboard)
                           └─► Android ActionReceiptCard (Copy · Share · Email · Calendar)
```

---

## Repository Layout

* `app/` — Native Android Jetpack Compose client (`HomePathScreen`, `InteractiveSkillLessonScreen`, `DrillRecorderScreen`, `CoachingResultScreen`, `ProfilePreferencesScreen`, `ActionConfirmationCard`, `ActionReceiptCard`, `OpsAgentClient`, `TelemetryEngine`).
* `backend/` — FastAPI + Google ADK service deployed on Cloud Run (`main.py`, `speakstreak_agent/`), Firestore persistence, optional `OPS_WEBHOOK_URL` dispatcher, and live HTML `/dashboard` audit console.

---

## Judge Quickstart

1. Install the signed APK from the **`v1.0-demo`** GitHub Release on Android 13+ (`minSdk 33`).
2. Explore **Practice** in both **Workday** and **Room scale** views, toggle Light/Dark themes in **Profile**, test **Listen to prompt** in Lesson 3, and run Lesson 4 **Boss Roleplay**.
3. Switch the top toggle to **Action Ops**, speak freely (or tap `?` examples), inspect/edit the proposed payload & `polished_dispatch`, confirm execution, and verify the live audit entry at https://speakstreak-ops-agent-164394914797.asia-south1.run.app/dashboard.
