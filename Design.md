# SpeakStreak — Design & Zero-Burn Duolingo Architecture Document

## 1. Product Vision & Zero-Burn Philosophy
**SpeakStreak** is an Android (`minSdk = 33`) Duolingo-grade workplace speaking coach delivering bite-sized skill exercises and 60-second Indian workplace voice drills with **zero cloud audio burn**. Every stage of audio capture, Indian English (`en-IN`) speech-to-text, Indian English (`en-IN`) character Text-to-Speech, word counting, WPM cadence analysis, exact filler-word & per-word breakdown detection, RMS hesitation pause measurement, XP/Crown progression, and calendar-day streak persistence runs **100% on-device**. Only a compact, text-only transcript plus verified local telemetry is sent to Gemini 4 via **Firebase AI Logic** (`Firebase.ai(backend = GenerativeBackend.googleAI())` + `Firebase.appCheck` attestation, requiring zero client-side API keys and zero hardcoded debug tokens).

---

## 2. Modern 6-Character Corporate Cast & Non-Repeating Domain Pairs
Every workplace course pairs **two distinct, borderless 1.3x upper-body corporate vector personas** (Mentor for Lessons 1–3 + Challenger for Lesson 4 Boss Roleplay), guaranteeing zero duplicate pairs on any path:

| Domain | Mentor (Lessons 1–3 & Right Mascot) | Challenger (Lesson 4 Boss & Left Mascot) | Framework |
| --- | --- | --- | --- |
| **Sales** | **Kabir** (`MALE` · *Growth Sales Lead*) | **Naina** (`FEMALE` · *Sharp Enterprise Buyer*) | `PREP` |
| **HR** | **Ananya** (`FEMALE` · *People Partner*) | **Kabir** (`MALE` · *Hiring Manager*) | `STAR` |
| **Finance** | **Rohan** (`MALE` · *FP&A Director*) | **Naina** (`FEMALE` · *Skeptical CFO*) | `PREP` |
| **Healthcare** | **Ananya** (`FEMALE` · *Clinical Coach*) | **Rohan** (`MALE` · *Hospital Ops Lead*) | `PREP` |
| **Ops** | **Arjun** (`MALE` · *Operations Lead*) | **Tara** (`FEMALE` · *Incident Escalation Head*) | `STAR` |
| **Tech** | **Tara** (`FEMALE` · *Staff Architect*) | **Arjun** (`MALE` · *Product Stakeholder*) | `STAR` |

### Borderless 1.3x Corporate Vector Avatars & Interactive Gesture Stage (`CharacterAvatar.kt` + `InteractiveCharacterStage.kt`)
- **Borderless 1.3x Scaling & Safe Gesture Inset**: Characters render directly on the Dark (`#131F24`) / Light (`#FFFFFF`) canvas with zero box background, zero border stroke, and internal safe gesture padding (`AVATAR_CANVAS_SAFE_INSET_FRACTION = 0.11f`) at `98.dp` on `HomePathScreen`, `110.dp` in `CharacterDialogueBubble`, and `136.dp` in `InteractiveCharacterStage`.
- **Gender-Accurate Modern Corporate Craftsmanship (`CoachCharacter.gender` + `CharacterVisualStyle`)**:
  - **Male Professionals (`Kabir`, `Rohan`, `Arjun`)**: Broad tailored navy/charcoal/deep-teal blazer shoulders over crisp white collared dress shirts + silk ties/lapel pins, structured masculine jaw/chin Bezier contours, and distinct male hairstyles (textured side-part, swept-back hair + contoured trimmed beard & titanium rectangular glasses, sharp short crop).
  - **Female Professionals (`Naina`, `Ananya`, `Tara`)**: Softly sculpted oval/heart feminine face contours, slender necks, delicate outer eyelashes, poised arched Bezier eyebrows (never blocky frowns), warm natural rose/berry lip tones, layered Bezier hairstyles (shoulder-length waves + thin gold geometric glasses, sleek executive low bun + micro-bindi, angled sleek bob), gold/pearl stud earrings, and tailored burgundy/sapphire/plum women's lapel blazers over V-neck blouses or a smart modern formal kurti collar.
- **Live Gesture States (`CharacterStageMode`)**:
  - `IDLE_READY`: Friendly **waving hand** + subtle torso breathing motion welcoming the learner.
  - `LISTENING` (Live Mic Active): **Leans forward (+4.5°), nods gently, lifts one hand near ear**, and pulses rhythmic listening beats synced smoothly via `animateFloatAsState` to live speech activity.
  - `SPEAKING` (`en-IN` TTS Playing): Animated **open/close syllable lip-sync** + **open-palm presenting gesture**.
  - `ANALYZING` (Gemini 4 Loading): **Hand-on-chin thinking pose** with curious head tilt (`-3.8°`).
  - `RESULT_CELEBRATE` (`80+` Clarity): Energetic **double-hand celebration bounce** with sparkle accents.
  - `RESULT_ENCOURAGE` (`65–79` Clarity): Encouraging **applause & rhythmic nod**.
  - `RESULT_NUDGE` (`<65` Clarity): Supportive **open-hand coaching nudge** with poised executive raised eyebrow.

---

## 3. Smooth Cubic Bezier Winding Path & Spring Physics

### Winding Path Connectors (`LessonPathConnector.kt`)
- Replaces dashed lines with continuous **cubic Bezier S-curve paths** (`Path.cubicTo`, `Stroke(width = 6.dp, cap = StrokeCap.Round)`) with vertical entry/exit tangents and `~76.dp` total vertical clearance between node subtitle rows so curves never collide with titles or floating pills.
- Upcoming segments render in muted structural track color (`#2B3E47` dark / `#E5E5E5` light); completed segments animate a smooth progressive fill in signature Feather Green (`#58CC02`) via `animateFloatAsState(tween(600, FastOutSlowInEasing))` + `PathMeasure.getSegment(...)`.

### Spring Physics & Transitions (`DuoControls.kt` + `SpeakStreakNavHost.kt`)
- `Duo3DButton` (`4.dp` lip) and `DuoLessonNode` (`6.dp` lip) use `animateDpAsState` with `spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)`.
- Active lesson node displays a continuous gentle vertical float (`START_PILL_FLOAT_MS = 950ms`) on its `"START"` pill plus a soft pulsing halo ring (`NODE_HALO_PULSE_MS = 1,150ms`).
- Unit & sheet progress bars animate smoothly (`tween(600, FastOutSlowInEasing)`), domain switches trigger staggered fade + upward slide path entrances (`STAGGER_ITEM_DELAY_MS = 65ms`), and `SpeakStreakNavHost` transitions smoothly with horizontal slide + fade (`NAV_TRANSITION_DURATION_MS = 320ms`).

---

## 4. Zero-Asset Duolingo Sound Design & Gender-Matched `en-IN` Character Voices

### Procedural 16-Bit 44.1kHz PCM Musical Sound Engine (`SoundEffect.kt` + `PcmSoundSynthesizer.kt` + `SoundEffectsManager.kt`)
- **Zero External Audio Assets, Zero Generic Button Clicks & Zero Harsh DTMF Beeps**: Synthesizes 6 warm, musical 16-bit signed mono 44.1kHz PCM waveforms (fundamental sine + soft 2x/3x harmonic shimmer + click-free raised-cosine attack + exponential decay) wrapped in standard 44-byte `RIFF`/`WAVE` headers inside `context.cacheDir/speakstreak_sfx_v1`:
  - `MIC_START`: `85ms` clean rising two-note blip (`C5 523.25Hz → G5 783.99Hz`) with a `120ms` (`MIC_START_SOUND_DELAY_MS`) pre-capture guard so `SpeechRecognizer` never self-records the UI blip.
  - `MIC_STOP`: `85ms` soft falling two-note blip (`G5 → C5`).
  - `ANSWER_CORRECT`: `220ms` bright rising major triad chime (`C5 → E5 → G5`).
  - `ANSWER_WRONG`: `200ms` soft muted descending two-note boop (`310Hz → 230Hz`).
  - `LESSON_START`: `260ms` energetic upbeat 3-note arpeggio (`C5 → E5 → G5`).
  - `LESSON_COMPLETE`: `520ms` celebratory 4-note C-major fanfare chord (`C5 → E5 → G5 → C6`).
- **Low-Latency `SoundPool` & Persisted Top-Bar Mute Toggle**: `SoundEffectsManager` preloads all 6 clips on `Dispatchers.IO` (`USAGE_GAME`, `CONTENT_TYPE_SONIFICATION`, `maxStreams = 4`), persists `is_sound_enabled` (default `true`) in `SharedPreferences` toggled via the `DomainTopBar` speaker icon (`sound_toggle_button`), and releases native memory in `ViewModel.onCleared()`.

### Android 13+ Package Visibility & Gender-Matched Character Voices (`AndroidManifest.xml` + `CharacterVoicePlayer.kt`)
- **Samsung S24 Ultra / API 33+ TTS Binding**: Declares `<intent><action android:name="android.intent.action.TTS_SERVICE" /></intent>` inside `<queries>` in `AndroidManifest.xml` and binds `AudioAttributes(USAGE_MEDIA, CONTENT_TYPE_SPEECH)` so character speech works reliably even when the ringer is on vibrate.
- **Gender-Matched `en-IN` Voice Discovery & Cold-Start Queuing**: `CharacterVoicePlayer` inspects installed `TextToSpeech` `Voice` descriptors (Google Speech Services & Samsung TTS), selecting male `en-IN` voices for `Kabir`, `Rohan`, and `Arjun` and female `en-IN` voices for `Naina`, `Ananya`, and `Tara` paired with calibrated pitch/rate tuning and cold-start utterance queuing.

---

## 5. Verbatim Live Filler Recovery & Structured Workplace Grammar Coaching
- **Verbatim STT & Transient Vocal Disfluency Recovery (`AppConfig.STT_ENABLE_FORMATTING = false` + `SegmentDisfluencyTracker`)**:
  - Disables `RecognizerIntent.EXTRA_ENABLE_FORMATTING` by default so Android's recognizer preserves raw spoken words instead of auto-cleaning filler habits.
  - `SegmentDisfluencyTracker` inside `SpeechCaptureManager` tracks the per-segment maximum count of each `VOCAL_DISFLUENCY_WORDS` token (`um`, `umm`, `uh`, `uhh`, `er`, `err`, `ah`, `ahh`, `hmm`, `hm`) seen across `onPartialResults` (never summing repeated partial updates) and adds `max(0, segmentPeakCount - finalizedSegmentCount)` into session-level `recoveredDisfluencies` on segment finalization, merging them into live `DrillRecorderScreen` badges and final `TelemetryEngine.analyze(..., extraDetectedFillers)` for both Lesson 3 (`VOICE_DRILL`) and Lesson 4 (`BOSS_ROLEPLAY`).
- **40-Entry Filler/Fluff Lexicon & Contraction-Safe Normalization (`TelemetryEngine.kt`)**:
  - Matches 19 multi-word fluff phrases (`"at the end of the day"`, `"to be honest"`, `"stuff like that"`, `"something like that"`, `"actually speaking"`, `"basically speaking"`, `"in terms of"`, `"more or less"`, `"you know"`, `"i mean"`, `"kind of"`, `"sort of"`, `"so yeah"`, `"yeah so"`, `"okay so"`, `"ok so"`, `"you see"`, `"i guess"`, `"like that"`) longest-first before 21 single-word fillers (`"basically"`, `"actually"`, `"literally"`, `"honestly"`, `"obviously"`, `"essentially"`, `"like"`, `"kinda"`, `"sorta"`, `"tbh"`, `"um"`, `"umm"`, `"uh"`, `"uhh"`, `"er"`, `"err"`, `"ah"`, `"ahh"`, `"hmm"`, `"hm"`, `"right"`, `"well"`), masking matched spans and preserving contractions (`"won't"`, `"we've"`, `"you're"`) and hyphenated compounds (`"like-minded"`).
- **Gemini 4 Structured Grammar Check (`SpeakStreak_Coach_v2` + `CoachingResultScreen.kt`)**:
  - Extends `CoachingSchemaFactory` with `grammar_summary` and `grammar_corrections` (`[{ original, corrected, reason }]`, up to 3 concrete workplace grammar fixes covering agreement/tense slips, missing prepositions/articles, and Indian workplace redundancies like `"revert back"`, `"discuss about"`, `"prepone"`, `"more better"`, `"return back"`, `"cope up with"` while ignoring natural spoken contractions).
  - Renders a Duolingo-styled **Grammar Check** `Duo3DCard` showing Coral Red (`#FF4B4B`) strikethrough `original` → Feather Green (`#58CC02`) bold `corrected` + concise muted `reason` (or a `"Grammar looks sharp — no fixes needed!"` green pill when clean), alongside an accurate Fillers telemetry tile listing top detected filler words whenever `fillerCount > 0`.

---

## 6. Dual Light & Dark Palette & Preserved Zero-Burn Backend
- **Dark Theme**: Canvas `#131F24`, Card `#1B2B32`, Elevated `#223640`, Border/Lip `#2B3E47`, Text `#FFFFFF`, Muted `#8CA0AB`.
- **Light Theme**: Canvas `#FFFFFF`, Card `#F7F7F7`, Elevated `#EFEFEF`, Border/Lip `#E5E5E5`, Text `#3C3C3C`, Muted `#777777`.
- **Brand Accents**: Feather Green `#58CC02` (lip `#46A302` / `#58A700`), Sky Blue `#1CB0F6` (`#1899D6`), Streak Orange `#FF9600` (`#D67E00`), Coral Red `#FF4B4B` (`#EA2B2B`), Crown Gold `#FFC800` (`#D9A600`), Mastery Purple `#CE82FF` (`#A559D9`).
- **Preserved Backend Guardrails**: `AppCheckInitializer.kt` (first in `MainActivity.onCreate()`), `SpeechCaptureManager.kt` + `SpeechModelHelper.kt` (`en-IN` API 33+ segmented STT + domain biasing + disfluency delta recovery + RMS pause tracking), `CharacterVoicePlayer.kt` (auto-stopped before mic capture), `TelemetryEngine.kt` (`125–155` target WPM + expanded filler breakdown), and `GeminiCoachClient.kt` (`gemini-4-hydrogen`, `ThinkingLevel.LOW`, zero sampling overrides).

---

## 7. Modular MVVM File Tree (`com.speakstreak.app` + `com.example.MainActivity`)

```text
app/src/main/java/
├── com/example/
│   └── MainActivity.kt                         # configureAppCheck(this, intent) first -> reactive SpeakStreakTheme -> SpeakStreakNavHost
└── com/speakstreak/app/
    ├── config/
    │   └── AppConfig.kt                        # Gemini 4 (SpeakStreak_Coach_v2), API 33+ verbatim STT, 40-item FILLER_WORDS, VOCAL_DISFLUENCY_WORDS, UI tokens
    ├── logging/
    │   └── SpeakStreakLogger.kt                # Log.i("SpeakStreak", ...) logFunctionCall & logGenAiCall with sanitization
    ├── firebase/
    │   └── AppCheckInitializer.kt              # Idempotent Firebase.initialize + DebugAppCheckProviderFactory / Recaptcha + eager debug preflight
    ├── model/
    │   ├── CareerTrack.kt                      # 6 workplace domains (Sales, HR, Finance, Healthcare, Ops, Tech) + PREP/STAR
    │   ├── CoachCharacter.kt                   # Kabir, Naina, Ananya, Rohan, Arjun, Tara + pairForTrack(...) + reactionForScore(...)
    │   ├── Lesson.kt                           # LessonType, MultipleChoiceOption, WordChipItem, DomainUnitMeta (Mentor + Challenger), Lesson
    │   ├── DrillPrompt.kt                      # Scenario + framework + messy sampleTranscript/sampleDurationSeconds/sampleLongestPauseMs
    │   ├── SpeechTelemetry.kt                  # WPM, PaceStatus, fillerCount, fillerCountsByWord, FillerOccurrence spans, longestPauseMs
    │   └── CoachingResult.kt                   # Clarity score (0-100), verdict, topFix, rewrittenTranscript, frameworkSteps, GrammarCorrection
    ├── data/
    │   ├── PromptCatalog.kt                    # 6 core Indian workplace DrillPrompts
    │   ├── LessonCatalog.kt                    # 24 gamified path lessons + non-repeating Mentor/Challenger pairs + Boss Roleplay prompts
    │   ├── StreakStore.kt                      # SharedPreferences calendar-day streak (ISO YYYY-MM-DD)
    │   └── ProgressStore.kt                    # SharedPreferences completedLessonIds, totalXp, activeDomain, and isDarkTheme
    ├── audio/
    │   ├── SoundEffect.kt                          # 6 semantic Duolingo chimes/blips/fanfares + default gain & cache filename
    │   ├── PcmSoundSynthesizer.kt                  # Procedural 16-bit 44.1kHz mono PCM musical synthesizer + 44-byte WAV encoder
    │   └── SoundEffectsManager.kt                  # SoundPool (USAGE_GAME/SONIFICATION) preloader + persisted Sound On/Off toggle
    ├── speech/
    │   ├── SpeechCaptureState.kt                   # Finite SpeechCaptureState enum & SpeechCaptureListener (with onRecoveredDisfluenciesChanged)
    │   ├── SpeechModelHelper.kt                    # API 33+ en-IN on-device recognition support & download helper
    │   ├── SpeechCaptureManager.kt                 # Main-thread API 33+ segmented SpeechRecognizer, SegmentDisfluencyTracker, RmsPauseTracker
    │   └── CharacterVoicePlayer.kt                 # Gender-matched en-IN Android TextToSpeech wrapper (USAGE_MEDIA/SPEECH + cold-start queue)
    ├── telemetry/
    │   └── TelemetryEngine.kt                      # Pure on-device WPM, contraction-safe normalized filler breakdown + extraDetectedFillers merge
    ├── ai/
    │   ├── CoachingSchemaFactory.kt                # Gemini 4 Schema.obj(...) + grammar_summary/grammar_corrections + GenerationConfig (ThinkingLevel.LOW)
    │   ├── CoachingResultParser.kt                 # Direct org.json.JSONObject parser for CoachingResult & up to 3 GrammarCorrections
    │   └── GeminiCoachClient.kt                    # Firebase.ai(backend = GenerativeBackend.googleAI()) coaching client (SpeakStreak_Coach_v2)
    └── ui/
        ├── theme/
        │   ├── Color.kt                            # Duolingo Dark (#131F24) & Light (#FFFFFF) + brand & 3D lip colors
        │   ├── Type.kt                             # Bundled Nunito ExtraBold/Bold/SemiBold/Normal Typography
        │   └── SpeakStreakTheme.kt                 # Reactive Material 3 Light/Dark ColorScheme + SpeakStreakExtendedColors
        ├── components/
        │   ├── DuoControls.kt                      # MediumBouncy Duo3DButton, Duo3DCard, and DuoLessonNode (float START pill + pulsing halo)
        │   ├── LessonPathConnector.kt              # Smooth cubic Bezier S-curve Canvas connector + animated #58CC02 fill
        │   ├── CharacterAvatar.kt                  # Borderless 1.3x corporate vector illustrations + blink + 8 articulated arm poses
        │   ├── InteractiveCharacterStage.kt        # Live waving, ear-listening, lip-synced presenting, chin-thinking & score gesture stage
        │   ├── CharacterDialogueBubble.kt          # Borderless 1.3x avatar + comic speech bubble + en-IN speaker button
        │   └── DomainTopBar.kt                     # Left Domain Switcher pill + sheet; Right Streak, XP, 🔊/🔇 Sound & ☀️/🌙 Theme toggles
        ├── state/
        │   └── SpeakStreakUiState.kt           # Single immutable SpeakStreakUiState (with live recoveredDisfluencies) + sealed CoachingUiState
        ├── viewmodel/
        │   └── SpeakStreakViewModel.kt         # Central MVVM orchestrator for theme, 4-lesson path, TTS, STT, telemetry & Gemini 4
        └── screens/
            ├── CommonComponents.kt             # StreakBadgePill, XpBadgePill, FrameworkBadgePill, CircularBackButton
            ├── HomePathScreen.kt               # DomainTopBar + Unit Header + cubic Bezier S-curve 4-node path + Mentor & Challenger mascots
            ├── InteractiveSkillLessonScreen.kt # Lesson 1 (Sharp Opener) & Lesson 2 (Cut the Fluff) + slide-up check banners
            ├── DrillRecorderScreen.kt          # InteractiveCharacterStage + 60s tabular ring + 3D spring mic + Try Sample Speech
            ├── CoachingResultScreen.kt         # XP/Crown celebration + InteractiveCharacterStage + Clarity ring + Grammar Check + Before/After
            └── SpeakStreakNavHost.kt           # 4-route Navigation Compose graph with horizontal slide + fade transitions
```
