/*
 * Feature: Duolingo Interactive Skill Lessons — Sharp Opener & Cut the Fluff (InteractiveSkillLessonScreen)
 *
 * Detailed Overview:
 * Implements Lessons 1 and 2 in every CareerTrack's 4-lesson Duolingo path:
 * 1. Lesson 1 — Sharp Opener (+15 XP): Presents an animated upper-body CharacterDialogueBubble
 *    (with contextual role title & en-IN speaker playback) and 3 tactile 3D multiple-choice cards.
 * 2. Lesson 2 — Cut the Fluff (+20 XP): Presents a realistic filler-cluttered workplace sentence
 *    broken into tappable 3D word chips plus a live trimmed-sentence preview box.
 * 3. Smooth Progress & Slide-Up Check Banner: Animates the top lesson bar via animateFloatAsState
 *    (tween 600ms) and slides up Duolingo's Feather Green ("Nice! +XP") or Coral Red ("Almost!")
 *    bottom check banner.
 *
 * Primary Use Cases:
 * 1. Bite-Sized Habit Priming: Warms up executive framing and filler awareness before voice drills.
 * 2. Tactile Gamification: Authentic Duolingo progress bar, 3D chips, and slide-up check banners.
 */
package com.speakstreak.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CharacterMood
import com.speakstreak.app.model.Lesson
import com.speakstreak.app.model.LessonType
import com.speakstreak.app.model.MultipleChoiceOption
import com.speakstreak.app.model.WordChipItem
import com.speakstreak.app.ui.components.CharacterDialogueBubble
import com.speakstreak.app.ui.components.Duo3DButton
import com.speakstreak.app.ui.components.Duo3DCard
import com.speakstreak.app.ui.components.DuoButtonStyle
import com.speakstreak.app.ui.state.SpeakStreakUiState
import com.speakstreak.app.ui.theme.SpeakStreakTheme

/**
 * Renders Lesson 1 (SHARP_OPENER) or Lesson 2 (CUT_THE_FLUFF) with Duolingo's animated top progress
 * bar, upper-body character speech bubble, interactive cards/chips, and slide-up check banner.
 *
 * @param uiState Immutable SpeakStreakUiState snapshot.
 * @param onBack Callback returning to HomePathScreen.
 * @param onToggleCharacterVoice Callback playing/stopping the character's en-IN dialogue line.
 * @param onSelectOption Callback selecting a MultipleChoiceOption in Lesson 1.
 * @param onToggleWordChip Callback striking/restoring a WordChipItem in Lesson 2.
 * @param onSubmitCheck Callback evaluating the current selection ("CHECK").
 * @param onRetryCheck Callback dismissing the red "Almost!" banner to try again.
 * @param onContinueAfterPass Callback advancing back to the winding path after passing.
 */
@Composable
fun InteractiveSkillLessonScreen(
    uiState: SpeakStreakUiState,
    onBack: () -> Unit,
    onToggleCharacterVoice: () -> Unit,
    onSelectOption: (String) -> Unit,
    onToggleWordChip: (Int) -> Unit,
    onSubmitCheck: () -> Unit,
    onRetryCheck: () -> Unit,
    onContinueAfterPass: () -> Unit,
) {
    val lesson = uiState.activeLesson
    LaunchedEffect(lesson.id) {
        SpeakStreakLogger.logFunctionCall(
            fn = "InteractiveSkillLessonScreen",
            params = mapOf(
                "lessonId" to lesson.id,
                "lessonType" to lesson.type.name,
            ),
        )
    }

    val currentMood = when {
        uiState.skillCheckSubmitted && uiState.skillCheckPassed -> CharacterMood.CHEERING
        uiState.skillCheckSubmitted && !uiState.skillCheckPassed -> CharacterMood.SKEPTICAL
        else -> lesson.characterMood
    }

    val targetProgress = when {
        uiState.skillCheckSubmitted && uiState.skillCheckPassed -> 1.0f
        uiState.canSubmitSkillCheck -> 0.65f
        else -> 0.30f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(
            durationMillis = AppConfig.PROGRESS_ANIM_DURATION_MS,
            easing = FastOutSlowInEasing,
        ),
        label = "skill_lesson_progress",
    )

    Scaffold(
        topBar = {
            SkillLessonTopBar(
                lesson = lesson,
                progressFraction = animatedProgress,
                onBack = onBack,
            )
        },
        bottomBar = {
            SkillLessonBottomBar(
                uiState = uiState,
                onSubmitCheck = onSubmitCheck,
                onRetryCheck = onRetryCheck,
                onContinueAfterPass = onContinueAfterPass,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Text(
                    text = if (lesson.type == LessonType.SHARP_OPENER) {
                        stringResource(R.string.skill_opener_instruction)
                    } else {
                        stringResource(R.string.skill_fluff_instruction)
                    },
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground,
                )

                CharacterDialogueBubble(
                    character = lesson.character,
                    mood = currentMood,
                    dialogueText = lesson.characterPromptLine,
                    isSpeakingTts = uiState.isCharacterSpeaking,
                    onToggleSpeak = onToggleCharacterVoice,
                    roleOverride = lesson.characterRoleLabel,
                )

                when (lesson.type) {
                    LessonType.SHARP_OPENER -> {
                        SharpOpenerOptionsSection(
                            options = lesson.multipleChoiceOptions,
                            selectedOptionId = uiState.selectedOptionId,
                            submitted = uiState.skillCheckSubmitted,
                            onSelectOption = onSelectOption,
                        )
                    }

                    LessonType.CUT_THE_FLUFF -> {
                        CutTheFluffChipsSection(
                            chips = lesson.wordChips,
                            struckIndices = uiState.struckChipIndices,
                            onToggleChip = onToggleWordChip,
                        )
                    }

                    else -> Unit
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

/**
 * Duolingo lesson header with circular close/back button, animated green progress bar, and XP pill.
 *
 * @param lesson Active Lesson metadata.
 * @param progressFraction Animated lesson completion fraction in 0f..1f.
 * @param onBack Callback returning to HomePathScreen.
 */
@Composable
private fun SkillLessonTopBar(
    lesson: Lesson,
    progressFraction: Float,
    onBack: () -> Unit,
) {
    val ext = SpeakStreakTheme.extendedColors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularBackButton(
                contentDescription = stringResource(R.string.cd_back_to_path),
                testTag = "skill_lesson_back_button",
                onClick = onBack,
            )

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .weight(1f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(50)),
                color = ext.featherGreen,
                trackColor = ext.cardLip,
            )

            XpBadgePill(
                xpText = stringResource(R.string.path_xp_pill_format, lesson.xpReward),
            )
        }
    }
}

/**
 * Renders the 3 selectable Duolingo option cards for Lesson 1 (SHARP_OPENER).
 *
 * @param options Three candidate MultipleChoiceOptions.
 * @param selectedOptionId Currently selected option ID, if any.
 * @param submitted True while the check banner is open.
 * @param onSelectOption Callback invoked on card tap.
 */
@Composable
private fun SharpOpenerOptionsSection(
    options: List<MultipleChoiceOption>,
    selectedOptionId: String?,
    submitted: Boolean,
    onSelectOption: (String) -> Unit,
) {
    val ext = SpeakStreakTheme.extendedColors

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        options.forEach { option ->
            val isSelected = option.id == selectedOptionId
            val borderColor = when {
                submitted && isSelected && option.isCorrect -> ext.featherGreen
                submitted && isSelected && !option.isCorrect -> ext.coralRed
                isSelected -> ext.skyBlue
                else -> ext.cardLip
            }
            val fillColor = when {
                submitted && isSelected && option.isCorrect -> ext.featherGreen.copy(alpha = 0.14f)
                submitted && isSelected && !option.isCorrect -> ext.coralRed.copy(alpha = 0.14f)
                isSelected -> ext.skyBlue.copy(alpha = 0.14f)
                else -> ext.cardFace
            }

            Duo3DCard(
                containerColor = fillColor,
                borderColor = borderColor,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        enabled = !submitted,
                        role = Role.RadioButton,
                        onClick = { onSelectOption(option.id) },
                    )
                    .testTag("mc_option_${option.id}"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(borderColor.copy(alpha = 0.20f))
                            .border(width = 1.5.dp, color = borderColor, shape = RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = option.id,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (isSelected) borderColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Text(
                        text = option.text,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/**
 * Renders Lesson 2 (CUT_THE_FLUFF) interactive tappable word chips + live cleaned-sentence preview.
 *
 * @param chips Ordered WordChipItems forming the cluttered sentence.
 * @param struckIndices Indices currently tapped/struck out by the learner.
 * @param onToggleChip Callback toggling strikeout state on a chip.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CutTheFluffChipsSection(
    chips: List<WordChipItem>,
    struckIndices: Set<Int>,
    onToggleChip: (Int) -> Unit,
) {
    val ext = SpeakStreakTheme.extendedColors
    val totalFluffCount = chips.count { it.isFluff }
    val remainingSentence = chips
        .filter { it.index !in struckIndices }
        .joinToString(separator = " ") { it.text }
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = stringResource(R.string.skill_fluff_remaining_hint_format, totalFluffCount),
            style = MaterialTheme.typography.labelLarge,
            color = ext.skyBlue,
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            chips.forEach { chip ->
                val isStruck = chip.index in struckIndices
                val chipShape = RoundedCornerShape(14.dp)
                val border = if (isStruck) ext.coralRed else ext.cardLip
                val bg = if (isStruck) {
                    ext.coralRed.copy(alpha = 0.14f)
                } else {
                    ext.cardFace
                }

                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(chipShape)
                        .background(bg)
                        .border(width = 2.dp, color = border, shape = chipShape)
                        .clickable(
                            role = Role.Checkbox,
                            onClick = { onToggleChip(chip.index) },
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("word_chip_${chip.index}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = chip.text,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            textDecoration = if (isStruck) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                        color = if (isStruck) ext.coralRed else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        Duo3DCard(
            containerColor = ext.surfaceElevated,
            borderColor = ext.cardLip,
        ) {
            Text(
                text = stringResource(R.string.skill_fluff_preview_label),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = ext.featherGreen,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = remainingSentence,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/**
 * Renders either the standard bottom "CHECK" 3D button bar or Duolingo's animated slide-up
 * Feather Green ("Nice! +XP") / Coral Red ("Almost!") check banner.
 *
 * @param uiState Immutable SpeakStreakUiState.
 * @param onSubmitCheck Callback submitting the user's choice.
 * @param onRetryCheck Callback resetting a failed attempt.
 * @param onContinueAfterPass Callback returning to HomePathScreen on pass.
 */
@Composable
private fun SkillLessonBottomBar(
    uiState: SpeakStreakUiState,
    onSubmitCheck: () -> Unit,
    onRetryCheck: () -> Unit,
    onContinueAfterPass: () -> Unit,
) {
    val ext = SpeakStreakTheme.extendedColors

    Box(modifier = Modifier.fillMaxWidth()) {
        if (!uiState.skillCheckSubmitted) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Duo3DButton(
                    onClick = onSubmitCheck,
                    enabled = uiState.canSubmitSkillCheck,
                    playTapSound = false,
                    style = DuoButtonStyle.GREEN,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .testTag("skill_check_button"),
                ) {
                    Text(text = stringResource(R.string.cta_check_answer))
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.skillCheckSubmitted,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it }),
        ) {
            val isPass = uiState.skillCheckPassed
            val bannerBg = if (isPass) ext.correctBannerBg else ext.wrongBannerBg
            val accent = if (isPass) ext.featherGreen else ext.coralRed

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bannerBg)
                    .border(width = 2.dp, color = accent.copy(alpha = 0.45f))
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .testTag("skill_feedback_banner"),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(accent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isPass) Icons.Filled.CheckCircle else Icons.Filled.Close,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Text(
                                text = if (isPass) {
                                    stringResource(R.string.banner_nice_title)
                                } else {
                                    stringResource(R.string.banner_almost_title)
                                },
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = accent,
                            )
                        }

                        if (isPass && uiState.lastSkillEarnedXp > 0) {
                            XpBadgePill(
                                xpText = stringResource(
                                    R.string.banner_xp_earned_format,
                                    uiState.lastSkillEarnedXp,
                                ),
                            )
                        }
                    }

                    Text(
                        text = uiState.skillFeedbackText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Duo3DButton(
                        onClick = if (isPass) onContinueAfterPass else onRetryCheck,
                        playTapSound = !isPass,
                        style = if (isPass) DuoButtonStyle.GREEN else DuoButtonStyle.RED,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(if (isPass) "skill_continue_button" else "skill_retry_button"),
                    ) {
                        Text(
                            text = if (isPass) {
                                stringResource(R.string.cta_continue_path)
                            } else {
                                stringResource(R.string.cta_try_again)
                            },
                        )
                    }
                }
            }
        }
    }
}
