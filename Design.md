# SpeakStreak — Design & Zero-Burn Architecture Document

## 1. Product Vision & Zero-Burn Philosophy
**SpeakStreak** is an Android (API 33+) executive speaking coach delivering 60-second Indian workplace speaking drills with **zero cloud audio burn**. Every stage of audio capture, Indian English (`en-IN`) speech-to-text, word counting, WPM cadence analysis, exact filler-word & per-word breakdown detection, RMS hesitation pause measurement, and calendar-day streak persistence runs **100% on-device**. Only a compact, text-only transcript plus verified local telemetry is sent to Gemini 4 via **Firebase AI Logic** (`Firebase.ai(backend = GenerativeBackend.googleAI())` + `Firebase.appCheck` attestation, requiring zero client-side API keys and zero hardcoded debug tokens).

### Zero-Burn Cost & Latency Pipeline
1. **Android API 33+ Segmented On-Device STT (`₹0` cloud audio)**:
   - `minSdk = 33`, `compileSdk = 36.1`, `targetSdk = 36`.
   - `SpeechModelHelper` inspects on-device `en-IN` pack availability (`SpeechRecognizer.isOnDeviceRecognitionAvailable`, `checkRecognitionSupport`) across `installedOnDeviceLanguages`, `pendingOnDeviceLanguages`, and `supportedOnDeviceLanguages`, triggering `triggerModelDownload` with API 34+ `ModelDownloadListener` progress reporting (or API 33 1-arg fallback) and exposing non-blocking `SpeechModelState` (`Ready`, `Downloading(progress)`, `Installed`, `FallbackOnlineOnly`, `Error`) to the UI.
   - `SpeechCaptureManager` runs strictly on the Main thread (`Looper.getMainLooper()`), preferring `SpeechRecognizer.createOnDeviceSpeechRecognizer(context)` with automatic fallback to `SpeechRecognizer.createSpeechRecognizer(context)`.
   - Configures `RecognizerIntent` with `EXTRA_LANGUAGE` / `EXTRA_LANGUAGE_PREFERENCE` = `"en-IN"`, `EXTRA_ENABLE_FORMATTING` = `FORMATTING_OPTIMIZE_QUALITY`, `EXTRA_HIDE_PARTIAL_TRAILING_PUNCTUATION = true`, `EXTRA_MAX_RESULTS = 3`, per-track `EXTRA_BIASING_STRINGS` (`AppConfig.DOMAIN_BIASING_STRINGS`), and `EXTRA_SEGMENTED_SESSION` paired with `EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS = 60_000` so the microphone remains open continuously across mid-speech pauses.
   - Implements dual `RecognitionListener` callbacks (`onSegmentResults` + `onEndOfSegmentedSession` AND standard `onResults`), stitching finalized utterances into a committed `StringBuilder`, picking the highest-scoring candidate via `SpeechRecognizer.CONFIDENCE_SCORES`, restarting cleanly on `onResults`/`ERROR_NO_MATCH`/`ERROR_SPEECH_TIMEOUT` only while the 60s drill is active, preserving `RmsPauseTracker` pause measurement, and strictly stripping/never logging `onBufferReceived` audio bytes.
2. **Deterministic On-Device Telemetry (`0` AI tokens)**: `TelemetryEngine` computes word count, WPM (`125–155` target, `>= 170` rushing), whole-word/whole-phrase filler spans + per-word counts (`fillerCountsByWord` for `["um", "uh", "basically", "actually", "like", "you know"]`), and longest pause in milliseconds (`<= 2500ms` / `2.5s` steady) before any network call.
3. **No-Mic Sample Speech & Editable Transcript Loop**: `PromptCatalog` bundles 6 realistic Indian workplace scenarios (Sales, HR, Finance, Healthcare, Ops, Tech), each carrying a slightly messy filler-rich `sampleTranscript`, `sampleDurationSeconds`, and `sampleLongestPauseMs`. `DrillRecorderScreen` exposes a prominent `"Try Sample Speech"` toggle alongside an editable transcript field so the full `Telemetry -> Gemini 4 -> Coaching Result` loop works end-to-end without a live microphone.
4. **Strict Gemini 4 Structured Call (`Firebase.ai(backend = GenerativeBackend.googleAI())`)**:
   - Lazily initializes `GenerativeModel` with `AppConfig.DEFAULT_COACH_MODEL` (`gemini-4-hydrogen`, switchable in one constant to `STRETCH_INSIGHTS_MODEL = gemini-4-neon`).
   - Sets `thinkingConfig` strictly to `AppConfig.DEFAULT_THINKING_LEVEL` (`ThinkingLevel.LOW`; never `MINIMAL` or `thinkingBudget`).
   - Completely omits `temperature`, `topP`, and `topK`.
   - Attaches `AppConfig.COACH_SYSTEM_INSTRUCTION` directly as `systemInstruction` without explicit context caching.
   - Enforces `responseMimeType = "application/json"` and `CoachingSchemaFactory.createCoachingSchema()` matching `{ clarity_score, framework_used ("PREP"|"STAR"), one_line_verdict, top_fix, rewritten_answer, framework_breakdown: [{ step, text }] }`.
   - Parses directly via `org.json.JSONObject` in `CoachingResultParser` (clamping `clarity_score` to `0–100`) and logs the complete request and response via `SpeakStreakLogger.logGenAiCall(...)`.
5. **Local Calendar-Day Streak Persistence (`₹0` cloud DB)**: `StreakStore` persists `streak_count` and `last_completed_date` (ISO `YYYY-MM-DD` via `LocalDate.now()`) in `SharedPreferences` using `AppConfig` keys—incrementing at most once per calendar day and resetting to `1` if more than 1 calendar day was missed.

---

## 2. Stitch Visual Design Tokens

### Color Palette (`com.speakstreak.app.ui.theme.Color.kt`)
| Token | Hex | Role |
| --- | --- | --- |
| `Neutral` (Background) | `#0C0524` | Deep midnight violet full-bleed canvas |
| `Surface` | `#1C113B` | Primary Bento cards & top-bar pills |
| `SurfaceElevated` | `#26184F` | Selected tiles, nested transcript/rewrite boxes, telemetry tiles |
| `BorderSubtle` | `#342466` | 1dp subtle structural card & pill borders |
| `Primary` / `OnPrimary` | `#A683FB` / `#0C0524` | Primary CTA pills, Clarity Score ring, active icons |
| `Secondary` / `OnSecondary` | `#FF8AAF` / `#0C0524` | Streak flame, recording Mic FAB, Top Fix bar, filler highlights & chips |
| `Tertiary` / `OnTertiary` | `#6366F1` / `#070707` | Selected track 2dp border & dot, PREP/STAR badges |
| `OnSurface` / `OnSurfaceMuted` | `#F8F7FC` / `#B8B0D0` | Primary high-contrast copy and muted metadata |
| `Success` | `#34D399` | Target WPM (`125–155`), steady pause, rewritten label, en-IN pack installed |
| `Warning` | `#FBBF24` | Filler count cue, slow/slightly fast pace, long pause, online STT fallback |
| `Error` | `#FB7185` | Rushing WPM (`>= 170`), permission denied, real AI error cards |

### Typography (`com.speakstreak.app.ui.theme.Type.kt`)
Bundled locally in `app/src/main/res/font/` via `font-util` (`plus_jakarta_sans.ttf` + `inter.ttf`):
- **Headline Display (`displaySmall`)**: Plus Jakarta Sans Bold, `32sp` / `37sp` line-height / `-0.64sp` tracking (`tnum` tabular numerals on 60s countdown).
- **Headline Large (`headlineMedium`)**: Plus Jakarta Sans Bold, `24sp` / `30sp` (`SpeakStreak` title, Clarity Score, Telemetry values).
- **Headline Medium (`titleMedium`)**: Plus Jakarta Sans SemiBold, `18sp` / `23sp` (card & section headers, track names).
- **Body Large / Medium / Small**: Inter Regular `16sp`, `14sp`, `12sp`.
- **Label Large / Medium / Small**: Inter SemiBold `14sp`, `12sp`, `11sp` (CTAs, badges, metric captions).

### Shape & Spacing Scale
- Corner radii (`SpeakStreakShapes`): `8dp` (`sm`), `12dp` (`md`), `16dp` (`lg`), `24dp` (`xl`), `CircleShape` (`full`).
- Spacing grid: `4dp` (`xs`), `8dp` (`sm`), `12dp` (`md`), `16dp` (`base`), `20dp` (`lg`), `24dp` (`xl`), `32dp` (`xxl`).
- Adaptive responsiveness: `enableEdgeToEdge()`, `WindowInsets.safeDrawing`, centered `widthIn(max = 600.dp)`, and `>= 48dp` touch targets.

---

## 3. Final Modular MVVM File Tree (`com.speakstreak.app` + `com.example.MainActivity`)

```text
app/src/main/java/
├── com/example/
│   └── MainActivity.kt                         # Launcher Activity: configureAppCheck(this, intent) -> SpeakStreakTheme -> SpeakStreakNavHost
└── com/speakstreak/app/
    ├── config/
    │   └── AppConfig.kt                        # Models, ThinkingLevel.LOW, COACH_SYSTEM_INSTRUCTION, API 33+ en-IN STT, DOMAIN_BIASING_STRINGS, telemetry & streak keys
    ├── logging/
    │   └── SpeakStreakLogger.kt                # Log.i("SpeakStreak", ...) logFunctionCall & logGenAiCall with inline-data stripping & secret redaction
    ├── firebase/
    │   └── AppCheckInitializer.kt              # Firebase.initialize(context) + Firebase.appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory / Recaptcha) + eager debug preflight (firebase-bom:35.2.0)
    ├── model/
    │   ├── CareerTrack.kt                      # 6 Indian workplace tracks + SpeakingFramework (PREP/STAR)
    │   ├── DrillPrompt.kt                      # Scenario + framework + sampleTranscript/sampleDurationSeconds/sampleLongestPauseMs
    │   ├── SpeechTelemetry.kt                  # WPM, PaceStatus, fillerCount, fillerCountsByWord, FillerOccurrence spans, longestPauseMs
    │   └── CoachingResult.kt                   # Clarity score (0-100), verdict, topFix, rewrittenTranscript, frameworkSteps
    ├── data/
    │   ├── PromptCatalog.kt                    # 6 curated Indian workplace drills (Mumbai Sales, Pune HR, Bengaluru Finance, Chennai Healthcare, Bhiwandi Ops, Hyderabad Tech)
    │   └── StreakStore.kt                      # SharedPreferences calendar-day streak (LocalDate ISO YYYY-MM-DD, once/day increment, reset to 1 on >1-day gap)
    ├── speech/
    │   ├── SpeechCaptureState.kt               # Finite SpeechCaptureState enum & SpeechCaptureListener callback contract
    │   ├── SpeechModelHelper.kt                # API 33+ en-IN on-device recognition support inspection + API 34+ ModelDownloadListener / API 33 fallback download
    │   └── SpeechCaptureManager.kt             # Main-thread API 33+ segmented on-device SpeechRecognizer, domain biasing, CONFIDENCE_SCORES, RmsPauseTracker
    ├── telemetry/
    │   └── TelemetryEngine.kt                  # Pure on-device word count, WPM/rushing classification, whole-word/phrase filler breakdown, pause evaluation
    ├── ai/
    │   ├── CoachingSchemaFactory.kt            # Gemini 4 Schema.obj(...) + GenerationConfig (ThinkingLevel.LOW, application/json, NO temperature/topP/topK)
    │   ├── CoachingResultParser.kt             # Direct org.json.JSONObject parser clamping clarity_score to 0-100
    │   └── GeminiCoachClient.kt                # Lazy Firebase.ai(backend = GenerativeBackend.googleAI()) client exposing coach(...) with full logGenAiCall auditing
    └── ui/
        ├── theme/
        │   ├── Color.kt                        # Dark Bento hex tokens (#0C0524, #1C113B, #26184F, #A683FB, #FF8AAF, #6366F1)
        │   ├── Type.kt                         # Bundled Plus Jakarta Sans + Inter Typography
        │   └── Theme.kt                        # Material 3 SpeakStreakTheme + ExtendedColors + SpeakStreakShapes
        ├── state/
        │   └── SpeakStreakUiState.kt           # Single immutable SpeakStreakUiState + sealed CoachingUiState (Idle, Loading, Success, Error)
        ├── viewmodel/
        │   └── SpeakStreakViewModel.kt         # Single StateFlow<SpeakStreakUiState>, blank-transcript guard, Telemetry -> coach() -> StreakStore, onCleared cleanup
        └── screens/
            ├── CommonComponents.kt             # CircularBackButton, StreakBadgePill, FrameworkBadgePill
            ├── TrackSelectionScreen.kt         # Brand header, streak pill, 6-track Bento grid, scenario preview, Start 60s Drill CTA
            ├── DrillRecorderScreen.kt          # Scenario card, tabular 60s Canvas ring, en-IN model status chip, editable transcript, Try Sample Speech toggle, pulsing Mic FAB
            ├── CoachingResultScreen.kt         # Loading/Retry-Error/Success states, Clarity Score ring, Top Fix, 3 telemetry badges + filler breakdown, Before/After rewrite, PREP/STAR breakdown
            └── SpeakStreakNavHost.kt           # Navigation Compose graph wired to single StateFlow<SpeakStreakUiState>
```

---

## 4. Screen Flow & Feature Summary
1. **Track Selection (`TrackSelectionScreen`)**: Brand header + calendar-day streak pill -> Daily overview card -> 2-column 6-track Bento grid -> Live Indian workplace scenario preview card -> Sticky `"Start 60s Drill"` CTA.
2. **Drill Recorder (`DrillRecorderScreen`)**: Scenario card -> 144dp Canvas 60s timer ring (`tnum`) + live capture pill + non-blocking `en-IN` model status chip -> Editable Live Transcript card with real-time word & filler badges -> Prominent `"Try Sample Speech"` toggle -> 80dp pulsing Mic/Stop FAB (`RECORD_AUDIO` runtime permission) + `"Get Gemini Coaching"` CTA (guarded against blank transcripts).
3. **Coaching Result (`CoachingResultScreen`)**: Crisp Loading state / actionable Retry Error card / Success dashboard -> Clarity Score ring hero card + PREP/STAR pill + `one_line_verdict` -> `#FF8AAF` Top Fix callout -> 3-column local Telemetry Bento row + per-word filler breakdown chips -> Before (filler-highlighted) vs. After rewrite card -> 4-step `PREP`/`STAR` breakdown -> `"Pick Track"` & `"Retry Drill"` footer.
