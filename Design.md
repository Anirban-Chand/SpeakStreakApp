# SpeakStreak — Design & Zero-Burn Duolingo Architecture Document

## 1. Product Vision & Zero-Burn Philosophy
**SpeakStreak** is an Android (`minSdk = 33`) Duolingo-style workplace speaking coach delivering bite-sized skill exercises and 60-second Indian workplace voice drills with **zero cloud audio burn**. Every stage of audio capture, Indian English (`en-IN`) speech-to-text, Indian English (`en-IN`) character Text-to-Speech, word counting, WPM cadence analysis, exact filler-word & per-word breakdown detection, RMS hesitation pause measurement, XP/Crown progression, and calendar-day streak persistence runs **100% on-device**. Only a compact, text-only transcript plus verified local telemetry is sent to Gemini 4 via **Firebase AI Logic** (`Firebase.ai(backend = GenerativeBackend.googleAI())` + `Firebase.appCheck` attestation, requiring zero client-side API keys and zero hardcoded debug tokens).

### Zero-Burn Cost & Latency Pipeline
1. **Gamified 4-Lesson Path per Domain (`₹0` cloud burn for Lessons 1 & 2)**:
   - **Lesson 1 — Sharp Opener (`+15 XP`)**: Interactive 3-option multiple choice contrasting hedging/apologies against crisp `PREP`/`STAR` executive headlines, paired with Duolingo's animated slide-up Feather Green (`"Nice!"`) or Coral Red (`"Almost!"`) check banner.
   - **Lesson 2 — Cut the Fluff (`+20 XP`)**: Interactive word-chip strikeout exercise where learners tap filler tokens (`um`, `uh`, `basically`, `actually`, `like`, `you know`) to reveal a pure executive one-liner.
   - **Lesson 3 — Character Voice Drill (`+35 XP`)**: 60s On-Device Indian English STT + Gemini 4 coaching rep with full `"Try Sample Speech"` fallback.
   - **Lesson 4 — Boss Roleplay (`+50 XP` + Unit Crown)**: High-stakes stakeholder escalation using the live 60s STT + Gemini 4 pipeline, unlocking the domain's **Unit Crown**.
2. **Expressive Workplace Characters & On-Device `en-IN` Voice (`₹0` cloud TTS)**:
   - Four custom Jetpack Compose `Canvas` vector personas (`Vikram`, `Meera`, `Kabir`, `Dr. Ananya`) rendered across 4 expressive moods (`NEUTRAL`, `SKEPTICAL`, `HAPPY`, `CHEERING`).
   - `CharacterVoicePlayer` wraps Android `TextToSpeech` configured for `Locale("en", "IN")`, automatically halted via `stop()` before `SpeechCaptureManager.startCapture(...)` so microphone recording never captures TTS audio, and released via `shutdown()` inside `ViewModel.onCleared()`.
   - Dynamic Clarity Score reactions on `CoachingResultScreen`: `<65` `SKEPTICAL` constructive nudge, `65–79` `HAPPY` encouraging push, `80+` `CHEERING` celebration.
3. **Android API 33+ Segmented On-Device STT (`₹0` cloud audio)**:
   - `SpeechModelHelper` inspects on-device `en-IN` language packs (`SpeechRecognizer.isOnDeviceRecognitionAvailable`, `checkRecognitionSupport`) and triggers non-blocking `triggerModelDownload` with API 34+ `ModelDownloadListener` progress or API 33 fallback.
   - `SpeechCaptureManager` runs strictly on the Main thread (`Looper.getMainLooper()`), configuring `en-IN`, `FORMATTING_OPTIMIZE_QUALITY`, per-track `EXTRA_BIASING_STRINGS`, `EXTRA_SEGMENTED_SESSION` (`60,000ms`), `CONFIDENCE_SCORES` selection, and `RmsPauseTracker`.
4. **Deterministic On-Device Telemetry (`0` AI tokens)**:
   - `TelemetryEngine` computes word count, WPM (`125–155` target, `>= 170` rushing), whole-word/whole-phrase filler spans + `fillerCountsByWord`, and longest pause in milliseconds (`<= 2500ms` steady) before any network call.
5. **Strict Gemini 4 Structured Call (`Firebase.ai(backend = GenerativeBackend.googleAI())`)**:
   - Uses `AppConfig.DEFAULT_COACH_MODEL` (`gemini-4-hydrogen`, switchable in one constant to `gemini-4-neon`), `ThinkingLevel.LOW` (never `MINIMAL` or `thinkingBudget`), omits `temperature`/`topP`/`topK`, attaches `AppConfig.COACH_SYSTEM_INSTRUCTION`, enforces `application/json` + `CoachingSchemaFactory`, parses via `org.json.JSONObject` in `CoachingResultParser`, and logs via `SpeakStreakLogger.logGenAiCall(...)`.
6. **Local Persistence (`SharedPreferences`)**:
   - `StreakStore`: Calendar-day streak count + `lastCompletedDate` (`YYYY-MM-DD`).
   - `ProgressStore`: Completed lesson IDs across all 24 lessons, cumulative XP, active `CareerTrack`, and reactive Dark/Light theme boolean.

---

## 2. Authentic Duolingo Light & Dark Design System

### Dual Surface & Brand Palette (`AppConfig.kt`, `Color.kt`, `SpeakStreakTheme.kt`)
| Token | Dark Mode Hex | Light Mode Hex | Role |
| --- | --- | --- | --- |
| `Canvas` (Background) | `#131F24` | `#FFFFFF` | Full-bleed screen background |
| `CardFace` (Surface) | `#1B2B32` | `#F7F7F7` | 3D cards, speech bubbles, switcher pills |
| `SurfaceElevated` | `#223640` | `#EFEFEF` | Nested transcript/preview tiles & idle path nodes |
| `CardLip` (Border) | `#2B3E47` | `#E5E5E5` | `2dp` perimeter borders & neutral 3D lips |
| `Primary Text` | `#FFFFFF` | `#3C3C3C` | High-contrast rounded Nunito headlines & copy |
| `Muted Text` | `#8CA0AB` | `#777777` | Secondary captions & subtitles |
| `Feather Green` / Lip | `#58CC02` / `#46A302` | `#58CC02` / `#58A700` | Primary 3D CTAs, active path nodes, `"Nice!"` banner |
| `Sky Blue` / Lip | `#1CB0F6` / `#1899D6` | `#1CB0F6` / `#1899D6` | Selected options, TTS speaker icon, `PREP`/`STAR` pills |
| `Streak Orange` / Lip | `#FF9600` / `#D67E00` | `#FF9600` / `#D67E00` | Daily streak flame, Top Fix callout, Vikram blazer |
| `Coral Red` / Lip | `#FF4B4B` / `#EA2B2B` | `#FF4B4B` / `#EA2B2B` | `"Almost!"` banner, filler highlights, active stop mic |
| `Crown Gold` / Lip | `#FFC800` / `#D9A600` | `#FFC800` / `#D9A600` | Completed path nodes, XP bolt, Unit Crown celebration |
| `Mastery Purple` / Lip | `#CE82FF` / `#A559D9` | `#CE82FF` / `#A559D9` | Boss Roleplay nodes & Meera persona accents |

### Tactile 3D Geometry & Typography
- **Typography (`Type.kt`)**: Bundled `Nunito` Google Font (`app/src/main/res/font/nunito.ttf`) using `FontWeight.ExtraBold` and `FontWeight.Bold` for energetic Duolingo legibility, plus `tnum` tabular numerals on timers and telemetry tiles.
- **3D Pressable Controls (`DuoControls.kt`)**: `Duo3DButton` renders a `4dp` darker bottom lip (`AppConfig.DUO_BUTTON_LIP_DP`) that smoothly compresses downward on touch press; `DuoLessonNode` renders a `76dp` circular node with a `6dp` bottom lip and bouncing `"START"` callout pill.
- **Zero-Recreate Reactive Theme Toggle**: Driven strictly via `SpeakStreakViewModel.uiState.isDarkTheme` -> `SpeakStreakTheme(isDarkTheme)` + `WindowInsetsController`, never calling `Activity.recreate()` or `AppCompatDelegate.setDefaultNightMode`.

---

## 3. Modular MVVM File Tree (`com.speakstreak.app` + `com.example.MainActivity`)

```text
app/src/main/java/
├── com/example/
│   └── MainActivity.kt                         # configureAppCheck(this, intent) first -> reactive SpeakStreakTheme -> SpeakStreakNavHost
└── com/speakstreak/app/
    ├── config/
    │   └── AppConfig.kt                        # Gemini 4, API 33+ STT, Duolingo Light/Dark hexes, XP (+15/+20/+35/+50), TTS & store keys
    ├── logging/
    │   └── SpeakStreakLogger.kt                # Log.i("SpeakStreak", ...) logFunctionCall & logGenAiCall with sanitization
    ├── firebase/
    │   └── AppCheckInitializer.kt              # Idempotent Firebase.initialize + DebugAppCheckProviderFactory / Recaptcha + eager debug preflight
    ├── model/
    │   ├── CareerTrack.kt                      # 6 workplace domains (Sales, HR, Finance, Healthcare, Ops, Tech) + PREP/STAR
    │   ├── CoachCharacter.kt                   # Vikram, Meera, Kabir, Dr. Ananya + CharacterMood + reactionForScore(...)
    │   ├── Lesson.kt                           # LessonType (SHARP_OPENER, CUT_THE_FLUFF, VOICE_DRILL, BOSS_ROLEPLAY), WordChipItem, DomainUnitMeta
    │   ├── DrillPrompt.kt                      # Scenario + framework + messy sampleTranscript/sampleDurationSeconds/sampleLongestPauseMs
    │   ├── SpeechTelemetry.kt                  # WPM, PaceStatus, fillerCount, fillerCountsByWord, FillerOccurrence spans, longestPauseMs
    │   └── CoachingResult.kt                   # Clarity score (0-100), verdict, topFix, rewrittenTranscript, frameworkSteps
    ├── data/
    │   ├── PromptCatalog.kt                    # 6 core Indian workplace DrillPrompts
    │   ├── LessonCatalog.kt                    # 24 gamified path lessons (4 per domain) + 6 Boss Roleplay escalation DrillPrompts
    │   ├── StreakStore.kt                      # SharedPreferences calendar-day streak (ISO YYYY-MM-DD)
    │   └── ProgressStore.kt                    # SharedPreferences completedLessonIds, totalXp, activeDomain, and isDarkTheme
    ├── speech/
    │   ├── SpeechCaptureState.kt               # Finite SpeechCaptureState enum & SpeechCaptureListener
    │   ├── SpeechModelHelper.kt                # API 33+ en-IN on-device recognition support & download helper
    │   ├── SpeechCaptureManager.kt             # Main-thread API 33+ segmented SpeechRecognizer, domain biasing, RmsPauseTracker
    │   └── CharacterVoicePlayer.kt             # Shared en-IN Android TextToSpeech wrapper (mic-safe stop + onCleared shutdown)
    ├── telemetry/
    │   └── TelemetryEngine.kt                  # Pure on-device WPM, filler-word breakdown, and pause classification
    ├── ai/
    │   ├── CoachingSchemaFactory.kt            # Gemini 4 Schema.obj(...) + GenerationConfig (ThinkingLevel.LOW, no temperature/topP/topK)
    │   ├── CoachingResultParser.kt             # Direct org.json.JSONObject parser clamping clarity_score to 0-100
    │   └── GeminiCoachClient.kt                # Firebase.ai(backend = GenerativeBackend.googleAI()) coaching client
    └── ui/
        ├── theme/
        │   ├── Color.kt                        # Duolingo Dark (#131F24) & Light (#FFFFFF) + brand & 3D lip colors
        │   ├── Type.kt                         # Bundled Nunito ExtraBold/Bold/SemiBold/Normal Typography
        │   └── SpeakStreakTheme.kt             # Reactive Material 3 Light/Dark ColorScheme + SpeakStreakExtendedColors
        ├── components/
        │   ├── DuoControls.kt                  # Duo3DButton (4dp lip), Duo3DCard, and DuoLessonNode (bouncing START pill)
        │   ├── CharacterAvatar.kt              # Compose Canvas vector portraits for Vikram, Meera, Kabir, Dr. Ananya (4 moods)
        │   ├── CharacterDialogueBubble.kt      # Comic speech bubble + en-IN speaker IconButton
        │   └── DomainTopBar.kt                 # Left Domain Switcher pill + ModalBottomSheet; Right Streak, XP & ☀️/🌙 toggle
        ├── state/
        │   └── SpeakStreakUiState.kt           # Single immutable SpeakStreakUiState + sealed CoachingUiState
        ├── viewmodel/
        │   └── SpeakStreakViewModel.kt         # Central MVVM orchestrator for theme, 4-lesson path, TTS, STT, telemetry & Gemini 4
        └── screens/
            ├── CommonComponents.kt             # StreakBadgePill, XpBadgePill, FrameworkBadgePill, CircularBackButton
            ├── HomePathScreen.kt               # DomainTopBar + colored 3D Unit Header + winding S-curve 4-node path + mascots
            ├── InteractiveSkillLessonScreen.kt # Lesson 1 (Sharp Opener) & Lesson 2 (Cut the Fluff) + slide-up check banners
            ├── DrillRecorderScreen.kt          # Lesson 3 & Lesson 4 character prompt, 60s tabular ring, 3D mic, Try Sample Speech
            ├── CoachingResultScreen.kt         # XP/Crown celebration, dynamic character score reaction, Clarity ring, Before/After & PREP/STAR
            └── SpeakStreakNavHost.kt           # 4-route Navigation Compose graph
```

---

## 4. Screen Flow & Feature Summary
1. **Winding Home Path (`HomePathScreen`)**: `DomainTopBar` (left active domain pill opening `ModalBottomSheet` across **Sales, HR, Finance, Healthcare, Ops, Tech** with `X/4` progress & Crowns; right Streak `🔥`, XP `⚡`, and instant `☀️`/`🌙` theme toggle) -> Colored 3D Unit Header banner -> Winding S-curve vertical path of 4 circular 3D nodes flanked by standing character mascots and a bouncing `"START"` pill.
2. **Interactive Skill Lessons (`InteractiveSkillLessonScreen`)**: Lesson 1 (`Sharp Opener`, `+15 XP` multiple choice) and Lesson 2 (`Cut the Fluff`, `+20 XP` tappable filler chips) with `CharacterDialogueBubble` (`en-IN` speaker button) and Duolingo's slide-up Feather Green (`"Nice!"`) / Coral Red (`"Almost!"`) bottom check banner.
3. **Voice Drill & Boss Roleplay (`DrillRecorderScreen`)**: Lesson 3 (`+35 XP`) and Lesson 4 (`+50 XP` + Unit Crown) featuring character scenario bubble (`en-IN` speaker button), non-blocking `en-IN` STT status chip, 60s tabular timer ring, tactile 3D Mic button (automatically halting TTS before capture), prominent `"Try Sample Speech"` switch, editable transcript with live word/filler counts, and `"GET GEMINI COACHING"` 3D CTA.
4. **Coaching Result (`CoachingResultScreen`)**: XP & Unit Crown celebration banner -> Dynamic character reaction bubble (`<65` skeptical, `65–79` encouraging, `80+` cheering + `en-IN` voice playback) -> Clarity Score ring + `PREP`/`STAR` pill + `one_line_verdict` -> Top Fix card -> 3 local telemetry tiles + per-word filler chips -> Before (Coral Red filler highlights) vs. After (Feather Green grounded rewrite) -> 4-step `PREP`/`STAR` breakdown -> `"PRACTICE AGAIN"` & `"CONTINUE PATH"` 3D buttons.
