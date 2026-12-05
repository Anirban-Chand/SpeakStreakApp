#!/usr/bin/env python3
"""Generate bundled Chirp 3 HD en-IN MP3 persona voice clips for SpeakStreak.

Extracts all persona pep talks, lesson prompts, scenario prompts, and score
reaction lines directly from the Kotlin catalogs under ``app/src/main/java`` and
synthesizes them via Google Cloud Text-to-Speech (``google-cloud-texttospeech``)
into ``app/src/main/res/raw/voice_<persona_id>_<clip>.mp3``.

Usage:
    pip install google-cloud-texttospeech
    python3 backend/scripts/generate_persona_voices.py [--force] [--dry-run]
"""

from __future__ import annotations

import argparse
from dataclasses import dataclass
from pathlib import Path
import re
import sys

REPO_ROOT = Path(__file__).resolve().parents[2]
APP_JAVA_DIR = REPO_ROOT / "app" / "src" / "main" / "java" / "com" / "speakstreak" / "app"
COACH_CHARACTER_KT = APP_JAVA_DIR / "model" / "CoachCharacter.kt"
PROMPT_CATALOG_KT = APP_JAVA_DIR / "data" / "PromptCatalog.kt"
LESSON_CATALOG_KT = APP_JAVA_DIR / "data" / "LessonCatalog.kt"
DEFAULT_OUTPUT_DIR = REPO_ROOT / "app" / "src" / "main" / "res" / "raw"

# Distinct Google Cloud Chirp 3 HD Indian English voices matched by character gender.
PERSONA_VOICES: dict[str, str] = {
    "naina": "en-IN-Chirp3-HD-Aoede",    # Female
    "ananya": "en-IN-Chirp3-HD-Kore",    # Female
    "tara": "en-IN-Chirp3-HD-Leda",      # Female
    "kabir": "en-IN-Chirp3-HD-Charon",   # Male
    "rohan": "en-IN-Chirp3-HD-Puck",     # Male
    "arjun": "en-IN-Chirp3-HD-Fenrir",   # Male
}

TRACK_CAST: dict[str, tuple[str, str]] = {
    "SALES": ("kabir", "naina"),
    "HR": ("ananya", "kabir"),
    "FINANCE": ("rohan", "naina"),
    "HEALTHCARE": ("ananya", "rohan"),
    "OPS": ("arjun", "tara"),
    "TECH": ("tara", "arjun"),
}

VALID_RES_FILENAME_RE = re.compile(r"^[a-z0-9_]+\.mp3$")


@dataclass(frozen=True)
class VoiceClip:
    persona_id: str
    clip_id: str
    text: str

    @property
    def filename(self) -> str:
        name = f"voice_{self.persona_id}_{self.clip_id}.mp3"
        if not VALID_RES_FILENAME_RE.match(name):
            raise ValueError(f"Invalid Android raw resource filename: {name}")
        return name

    @property
    def voice_name(self) -> str:
        return PERSONA_VOICES[self.persona_id]

    @property
    def tts_text(self) -> str:
        # Improve Chirp3 pronunciation for Indian Rupee symbol while keeping meaning identical.
        return self.text.replace("₹", "rupees ").strip()


def _extract_pep_talks(source: str) -> list[VoiceClip]:
    pattern = re.compile(
        r"\b(KABIR|NAINA|ANANYA|ROHAN|ARJUN|TARA)\s*\(.*?pathPepTalk\s*=\s*\"([^\"]+)\"",
        re.DOTALL,
    )
    clips: list[VoiceClip] = []
    for persona_upper, text in pattern.findall(source):
        clips.append(VoiceClip(persona_id=persona_upper.lower(), clip_id="pep", text=text))
    if len(clips) != 6:
        raise RuntimeError(f"Expected 6 pathPepTalk lines in CoachCharacter.kt, found {len(clips)}")
    return clips


def _extract_reactions(source: str) -> list[VoiceClip]:
    fn_match = re.search(r"fun reactionForScore\(.*?\n    \}", source, re.DOTALL)
    if not fn_match:
        raise RuntimeError("Could not locate reactionForScore in CoachCharacter.kt")
    fn_body = fn_match.group(0)

    cheering_start = fn_body.index("CLARITY_TIER_CHEERING_MIN")
    happy_start = fn_body.index("CLARITY_TIER_ENCOURAGING_MIN")
    skeptical_start = fn_body.index("else -> when (this)", happy_start)

    tier_blocks = [
        ("reaction_cheering", fn_body[cheering_start:happy_start]),
        ("reaction_happy", fn_body[happy_start:skeptical_start]),
        ("reaction_skeptical", fn_body[skeptical_start:]),
    ]

    line_re = re.compile(
        r"\b(KABIR|NAINA|ANANYA|ROHAN|ARJUN|TARA)\s*->\s*CharacterReaction\([^)]*?spokenLine\s*=\s*\"([^\"]+)\"",
        re.DOTALL,
    )
    clips: list[VoiceClip] = []
    for tier_clip, block in tier_blocks:
        found = line_re.findall(block)
        if len(found) != 6:
            raise RuntimeError(f"Expected 6 reactions for {tier_clip}, found {len(found)}")
        for persona_upper, spoken_line in found:
            clips.append(
                VoiceClip(
                    persona_id=persona_upper.lower(),
                    clip_id=tier_clip,
                    text=spoken_line,
                )
            )
    return clips


def _extract_track_scenarios(source: str, expected_count: int) -> dict[str, str]:
    pattern = re.compile(
        r"DrillPrompt\([^)]*?track\s*=\s*CareerTrack\.(SALES|HR|FINANCE|HEALTHCARE|OPS|TECH)"
        r"[^)]*?scenarioText\s*=\s*\"([^\"]+)\"",
        re.DOTALL,
    )
    found = dict(pattern.findall(source))
    if len(found) != expected_count:
        raise RuntimeError(f"Expected {expected_count} DrillPrompt scenarios, found {len(found)}")
    return found


def _extract_lesson_prompts(
    lesson_source: str,
    core_scenarios: dict[str, str],
    boss_scenarios: dict[str, str],
) -> list[VoiceClip]:
    clips: list[VoiceClip] = []
    track_names = list(TRACK_CAST.keys())
    track_positions: list[tuple[str, int]] = []
    for track in track_names:
        marker = f"CareerTrack.{track} -> listOf("
        idx = lesson_source.find(marker)
        if idx == -1:
            raise RuntimeError(f"Could not locate {marker} in LessonCatalog.kt")
        track_positions.append((track, idx))

    track_positions.sort(key=lambda item: item[1])
    lesson_prompt_re = re.compile(
        r'id\s*=\s*"\$\{slug\}_(l[12]_[a-z]+)".*?characterPromptLine\s*=\s*"([^"]+)"',
        re.DOTALL,
    )

    for idx, (track, start) in enumerate(track_positions):
        end = track_positions[idx + 1][1] if idx + 1 < len(track_positions) else len(lesson_source)
        block = lesson_source[start:end]
        mentor, challenger = TRACK_CAST[track]
        slug = track.lower()

        l1_l2 = lesson_prompt_re.findall(block)
        if len(l1_l2) != 2:
            raise RuntimeError(f"Expected 2 literal L1/L2 prompts for {track}, found {len(l1_l2)}")
        for suffix, prompt_line in l1_l2:
            clips.append(
                VoiceClip(
                    persona_id=mentor,
                    clip_id=f"{slug}_{suffix}",
                    text=prompt_line,
                )
            )

        clips.append(
            VoiceClip(
                persona_id=mentor,
                clip_id=f"{slug}_l3_voice",
                text=core_scenarios[track],
            )
        )
        clips.append(
            VoiceClip(
                persona_id=challenger,
                clip_id=f"{slug}_l4_boss",
                text=boss_scenarios[track],
            )
        )

    return clips


def collect_all_clips() -> list[VoiceClip]:
    coach_src = COACH_CHARACTER_KT.read_text(encoding="utf-8")
    prompt_src = PROMPT_CATALOG_KT.read_text(encoding="utf-8")
    lesson_src = LESSON_CATALOG_KT.read_text(encoding="utf-8")

    core_scenarios = _extract_track_scenarios(prompt_src, expected_count=6)
    boss_scenarios = _extract_track_scenarios(lesson_src, expected_count=6)

    clips = [
        *_extract_pep_talks(coach_src),
        *_extract_reactions(coach_src),
        *_extract_lesson_prompts(lesson_src, core_scenarios, boss_scenarios),
    ]
    return clips


def synthesize_clips(
    clips: list[VoiceClip],
    output_dir: Path,
    *,
    force: bool,
    dry_run: bool,
) -> tuple[int, int, int]:
    if not dry_run:
        output_dir.mkdir(parents=True, exist_ok=True)
        try:
            from google.cloud import texttospeech
        except ImportError as exc:
            raise SystemExit(
                "Missing dependency 'google-cloud-texttospeech'. "
                "Install with: pip install google-cloud-texttospeech"
            ) from exc
        client = texttospeech.TextToSpeechClient()
        audio_config = texttospeech.AudioConfig(
            audio_encoding=texttospeech.AudioEncoding.MP3,
        )
    else:
        texttospeech = None
        client = None
        audio_config = None

    generated_count = 0
    skipped_count = 0
    total_chars_generated = 0

    for clip in clips:
        dest = output_dir / clip.filename
        if dest.exists() and dest.stat().st_size > 0 and not force:
            skipped_count += 1
            print(f"[SKIP] {clip.filename} (already exists)")
            continue

        tts_input_text = clip.tts_text
        if dry_run:
            generated_count += 1
            total_chars_generated += len(tts_input_text)
            print(f"[DRY-RUN] {clip.filename} <- {clip.voice_name} ({len(tts_input_text)} chars)")
            continue

        assert texttospeech is not None and client is not None and audio_config is not None
        synthesis_input = texttospeech.SynthesisInput(text=tts_input_text)
        voice = texttospeech.VoiceSelectionParams(
            language_code="en-IN",
            name=clip.voice_name,
        )
        response = client.synthesize_speech(
            input=synthesis_input,
            voice=voice,
            audio_config=audio_config,
        )
        dest.write_bytes(response.audio_content)
        generated_count += 1
        total_chars_generated += len(tts_input_text)
        print(
            f"[OK]   {clip.filename} <- {clip.voice_name} "
            f"({len(tts_input_text)} chars, {len(response.audio_content)} bytes)"
        )

    return generated_count, skipped_count, total_chars_generated


def parse_args(argv: list[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Generate SpeakStreak Chirp 3 HD en-IN MP3 persona voice assets.",
    )
    parser.add_argument(
        "--force",
        action="store_true",
        help="Regenerate MP3 files even if they already exist.",
    )
    parser.add_argument(
        "--dry-run",
        action="store_true",
        help="Extract all clips and print target filenames/character counts without calling Cloud TTS.",
    )
    parser.add_argument(
        "--output-dir",
        type=Path,
        default=DEFAULT_OUTPUT_DIR,
        help=f"Target directory for MP3 files (default: {DEFAULT_OUTPUT_DIR}).",
    )
    return parser.parse_args(argv)


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv)
    clips = collect_all_clips()
    generated, skipped, total_chars = synthesize_clips(
        clips=clips,
        output_dir=args.output_dir,
        force=args.force,
        dry_run=args.dry_run,
    )
    print(
        f"\nSummary: total_clips={len(clips)}, generated={generated}, "
        f"skipped={skipped}, total_characters_generated={total_chars}"
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
