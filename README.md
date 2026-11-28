# SpeakStreak — 60-Second AI Speaking Coach for Indian Professionals

**SpeakStreak** is a Duolingo-style native Android app that helps early-to-mid-career Indian professionals nail high-stakes 60-second workplace moments—from client pricing pushbacks and CFO variance reviews to crisp daily standups—without uploading raw audio to the cloud.

* **Live Judge Portal & Web Sandbox (Cloud Run):** https://speakstreak-app-722899733001.asia-south1.run.app
* **90-Second Demo Video:** `<ADD_YOUR_YOUTUBE_DEMO_URL>`
* **Platform:** Native Android (Kotlin, Jetpack Compose, Material 3, `minSdk 33`)

---

## The Problem

In Indian workplaces across Sales, HR, Finance, Healthcare, Ops, and Tech, professionals rarely get ten minutes to make their case—they get **60 seconds**. Under pressure, capable speakers ramble with fillers (*"basically"*, *"actually"*, *"you know"*), lose structure, or slip on common workplace phrasing (*"revert back"*, *"discuss about"*).

Existing AI speaking coaches stream raw audio to cloud LLMs, driving up API costs, adding lag over patchy mobile networks, raising workplace privacy concerns, and feeling like rigid interview forms rather than a daily habit.

---

## Solution & Zero-Burn Hybrid Architecture

SpeakStreak keeps audio capture and speech telemetry completely on-device at **₹0 cloud audio cost**, sending only a compact text transcript and local metrics to Gemini 4 for structured coaching.

```text
[ Android Mic (en-IN) ]
          │
          ▼
[ SpeechCaptureManager ] ──► SpeechRecognizer.createOnDeviceSpeechRecognizer()
          │                   (Segmented stitching across pauses + transient
          │                    disfluency recovery; ₹0 cloud audio uploaded)
          ▼
[ TelemetryEngine (On-Device) ] ──► WPM, expanded filler/fluff lexicon, longest pause
          │
          ▼  (Compact ~500-token text + telemetry payload only)
[ Firebase AI Logic + App Check ] ──► gemini-4-hydrogen (ThinkingLevel.LOW)
          │                           Native Structured JSON Output
          ▼
[ CoachingResultScreen ] ──► Clarity Score (0–100), One-Line Verdict, Top Fix,
                             Grounded Before/After Rewrite, PREP/STAR Breakdown,
                             Indian Workplace Grammar Check & Streak Update