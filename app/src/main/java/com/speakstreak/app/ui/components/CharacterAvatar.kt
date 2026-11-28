/*
 * Feature: Borderless Gender-Accurate Modern Corporate Character Illustrations (CharacterAvatar)
 *
 * Detailed Overview:
 * Renders SpeakStreak's 6 modern Indian corporate professionals (Kabir, Naina, Ananya, Rohan, Arjun,
 * Tara) as polished, borderless upper-body Compose Canvas vector illustrations scaled 1.3x larger
 * with internal safe gesture padding so waving, ear-listening, presenting, thinking, and celebration
 * hands never clip at the composable edges:
 * - Zero box background, zero border stroke, and zero outer clip—characters stand naturally right on
 *   SpeakStreak's Dark (#131F24) and Light (#FFFFFF) canvases like Duolingo's path characters.
 * - Explicit gender-accurate anatomy & corporate styling driven by CoachCharacter.gender and
 *   CoachCharacter.visualStyle:
 *   * Male Professionals (Kabir, Rohan, Arjun): Broad tailored blazer shoulders, clean masculine neck,
 *     sculpted angular jaw/chin Bezier contour, distinct male Bezier hairstyles (textured side-part,
 *     swept-back executive + contoured trimmed beard & titanium glasses, sharp short crop), and
 *     tailored navy/charcoal/deep-teal blazers over crisp white collared shirts & ties/lapel pins.
 *   * Female Professionals (Naina, Ananya, Tara): Softly sculpted oval/heart feminine face contour,
 *     slender neck, delicate upper eyelashes, refined arched Bezier eyebrows (poised & confident,
 *     never angry blocky frowns), warm natural rose/berry lip tones, layered Bezier hairstyles
 *     (shoulder-length waves + gold geometric glasses, sleek executive low bun + bindi, angled sleek
 *     bob), minimalist gold/pearl stud earrings, and tailored jewel-tone/burgundy/sapphire/plum
 *     women's lapel blazers over V-neck blouses or a smart modern formal kurti collar.
 * - Smooth articulated forearms, crisp shirt cuffs, and sculpted palms/thumbs across all 8
 *   CharacterArmPose modes plus periodic natural eye blinking (AVATAR_BLINK_CYCLE_MS = 3,600ms).
 *
 * Primary Use Cases:
 * 1. Borderless 1.3x Path Mascots (98.dp): Standing directly on HomePathScreen beside winding nodes.
 * 2. Skill Lesson Dialogue Headers (110.dp): Animated lip-sync + presenting gestures in CharacterDialogueBubble.
 * 3. Interactive Speaking & Result Stage (136.dp): Live gestures in InteractiveCharacterStage.
 */
package com.speakstreak.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.model.CharacterGender
import com.speakstreak.app.model.CharacterHairStyle
import com.speakstreak.app.model.CharacterMood
import com.speakstreak.app.model.CoachCharacter
import com.speakstreak.app.model.CorporateAttireStyle
import com.speakstreak.app.model.EarringStyle
import com.speakstreak.app.model.EyewearStyle
import com.speakstreak.app.model.FacialHairStyle
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Articulated arm and hand gesture poses supported by the borderless upper-body vector renderer.
 */
enum class CharacterArmPose {
    /** Tailored relaxed blazer arms at the sides for calm standing states. */
    RESTING,

    /** Friendly raised waving hand welcoming the learner on IDLE / READY. */
    WAVE,

    /** Attentive lean-in with one hand lifted near the ear + rhythmic listening pulse. */
    LISTENING_EAR,

    /** Open-palm expressive presenting gesture while character TTS speaks. */
    SPEAKING_PALM,

    /** Thoughtful hand-on-chin pose while Gemini 4 analyzes the transcript. */
    THINKING_CHIN,

    /** Energetic double-hand raised celebration for 80+ Clarity Scores & Unit Crowns. */
    CELEBRATE_DOUBLE_UP,

    /** Encouraging clasped/applause hands in front of blazer for 65-79 Clarity Scores. */
    APPLAUSE_CLAP,

    /** Supportive open-hand coaching gesture for <65 Clarity Scores or Challenger prompts. */
    COACHING_NUDGE,
}

/**
 * Internal safe drawing viewport inside the borderless Canvas ensuring waving/raised hands,
 * celebration sparkles, sound arcs, and body tilt/bob never clip at composable edges.
 *
 * @property leftPx Left inset in pixels.
 * @property topPx Top inset in pixels.
 * @property widthPx Safe inner width in pixels.
 * @property heightPx Safe inner height in pixels.
 */
private data class SafeAvatarViewport(
    val leftPx: Float,
    val topPx: Float,
    val widthPx: Float,
    val heightPx: Float,
) {
    /** Maps normalized X [0f..1f] into canvas pixel X within the safe viewport. */
    fun x(nx: Float): Float = leftPx + (widthPx * nx)

    /** Maps normalized Y [0f..1f] into canvas pixel Y within the safe viewport. */
    fun y(ny: Float): Float = topPx + (heightPx * ny)

    /** Maps normalized (nx, ny) into a Canvas Offset within the safe viewport. */
    fun pt(nx: Float, ny: Float): Offset = Offset(x(nx), y(ny))
}

/**
 * Renders a borderless, gender-accurate modern Indian corporate upper-body character directly onto
 * the canvas with natural periodic eye blinking, smooth Bezier contours, and articulated hand gestures.
 *
 * @param character Persona to illustrate (KABIR, NAINA, ANANYA, ROHAN, ARJUN, TARA).
 * @param mood Facial expression (NEUTRAL, SKEPTICAL, HAPPY, CHEERING).
 * @param size Outer borderless composable size (defaults to AppConfig.AVATAR_PATH_SIZE_DP.dp).
 * @param modifier Additional Compose Modifier.
 * @param armPose Articulated hand/arm gesture pose (defaults to RESTING, or CELEBRATE on CHEERING).
 * @param gestureWave [-1f..1f] continuous oscillation driving waving, clapping, or listening beats.
 * @param mouthOpenFraction [0f..1f] animated syllable mouth opening while TTS speaks.
 * @param bodyTiltDegrees Subtle head/torso tilt angle in degrees (lean-in or curious tilt).
 * @param verticalBobDp Vertical bounce/breathing offset in dp.
 */
@Composable
fun CharacterAvatar(
    character: CoachCharacter,
    mood: CharacterMood,
    size: Dp = AppConfig.AVATAR_PATH_SIZE_DP.dp,
    modifier: Modifier = Modifier,
    armPose: CharacterArmPose = if (mood == CharacterMood.CHEERING) {
        CharacterArmPose.CELEBRATE_DOUBLE_UP
    } else {
        CharacterArmPose.RESTING
    },
    gestureWave: Float = 0f,
    mouthOpenFraction: Float = 0f,
    bodyTiltDegrees: Float = 0f,
    verticalBobDp: Float = 0f,
) {
    // Natural periodic blink every 3.6s
    val infiniteBlink = rememberInfiniteTransition(label = "avatar_blink_${character.name}")
    val blinkProgress by infiniteBlink.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = AppConfig.AVATAR_BLINK_CYCLE_MS
                0f at 0 using LinearEasing
                0f at 3150 using LinearEasing
                1f at 3260 using LinearEasing
                0f at 3390 using LinearEasing
                0f at AppConfig.AVATAR_BLINK_CYCLE_MS using LinearEasing
            },
            repeatMode = RepeatMode.Restart,
        ),
        label = "eyelid_blink",
    )

    Box(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = "${character.displayName}, ${character.roleTitle}"
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bobOffsetPx = verticalBobDp.dp.toPx()
            val insetX = this.size.width * AppConfig.AVATAR_CANVAS_SAFE_INSET_FRACTION
            val insetTop = this.size.height * 0.10f
            val insetBottom = this.size.height * 0.04f
            val vp = SafeAvatarViewport(
                leftPx = insetX,
                topPx = insetTop,
                widthPx = (this.size.width - insetX * 2f).coerceAtLeast(1f),
                heightPx = (this.size.height - insetTop - insetBottom).coerceAtLeast(1f),
            )

            withTransform({
                translate(left = 0f, top = bobOffsetPx)
                rotate(
                    degrees = bodyTiltDegrees,
                    pivot = vp.pt(0.50f, 0.88f),
                )
            }) {
                drawCorporateCharacter(
                    vp = vp,
                    character = character,
                    mood = mood,
                    armPose = armPose,
                    gestureWave = gestureWave,
                    blinkProgress = blinkProgress,
                    mouthOpenFraction = mouthOpenFraction,
                )
            }
        }
    }
}

/**
 * Draws the complete layered upper-body corporate professional inside the safe viewport.
 */
private fun DrawScope.drawCorporateCharacter(
    vp: SafeAvatarViewport,
    character: CoachCharacter,
    mood: CharacterMood,
    armPose: CharacterArmPose,
    gestureWave: Float,
    blinkProgress: Float,
    mouthOpenFraction: Float,
) {
    val style = character.visualStyle
    val skinTone = Color(style.skinHex)
    val skinShadow = shadeColor(skinTone, 0.84f)
    val skinHighlight = tintColor(skinTone, 0.10f)
    val hairColor = Color(style.hairHex)
    val hairHighlight = tintColor(hairColor, 0.18f)
    val blazerColor = Color(style.blazerHex)
    val blazerShadow = shadeColor(blazerColor, 0.76f)
    val blazerLapel = tintColor(blazerColor, 0.14f)
    val innerGarmentColor = Color(style.innerGarmentHex)
    val secondaryAccent = Color(character.secondaryHex)
    val lipColor = Color(style.lipHex)

    // 1. Back hair silhouettes (shoulder waves, sleek executive low bun, or angled bob)
    drawBackHairSilhouette(
        vp = vp,
        hairStyle = style.hairStyle,
        hairColor = hairColor,
        hairHighlight = hairHighlight,
    )

    // 2. Tailored corporate blazer, collar/blouse/tie, and neck
    drawCorporateTorsoAndNeck(
        vp = vp,
        gender = character.gender,
        attireStyle = style.attireStyle,
        blazerColor = blazerColor,
        blazerShadow = blazerShadow,
        blazerLapel = blazerLapel,
        innerGarmentColor = innerGarmentColor,
        secondaryAccent = secondaryAccent,
        skinTone = skinTone,
        skinShadow = skinShadow,
    )

    // 3.Resting side-arms tucked cleanly beside torso before head/foreground gestures
    if (armPose == CharacterArmPose.RESTING) {
        drawRestingBlazerArms(
            vp = vp,
            gender = character.gender,
            blazerColor = blazerColor,
            blazerShadow = blazerShadow,
        )
    }

    // 4. Ears, minimalist stud earrings, and gender-sculpted Bezier head/jaw contour
    drawEarsAndSculptedHead(
        vp = vp,
        gender = character.gender,
        earringStyle = style.earringStyle,
        skinTone = skinTone,
        skinShadow = skinShadow,
        skinHighlight = skinHighlight,
    )

    // 5. Facial hair (Rohan's contoured executive beard), nose contour, front Bezier hair, bindi, & glasses
    drawFrontHairBeardAndEyewear(
        vp = vp,
        gender = character.gender,
        style = style,
        hairColor = hairColor,
        hairHighlight = hairHighlight,
        skinShadow = skinShadow,
    )

    // 6. Expressive eyes (with natural blink, lashes & catchlights), arched brows, and natural lip/mouth
    drawCorporateFaceFeatures(
        vp = vp,
        gender = character.gender,
        mood = mood,
        blinkProgress = blinkProgress,
        mouthOpenFraction = mouthOpenFraction,
        lipColor = lipColor,
        secondaryAccent = secondaryAccent,
    )

    // 7. Foreground articulated arms, crisp shirt cuffs, and sculpted hands for active gestures
    if (armPose != CharacterArmPose.RESTING) {
        drawArticulatedCorporateArms(
            vp = vp,
            gender = character.gender,
            armPose = armPose,
            gestureWave = gestureWave,
            blazerColor = blazerColor,
            blazerShadow = blazerShadow,
            secondaryAccent = secondaryAccent,
            skinTone = skinTone,
            skinShadow = skinShadow,
        )
    }
}

/**
 * Draws smooth Bezier back-hair layers for female shoulder waves, low executive bun, or angled bob.
 */
private fun DrawScope.drawBackHairSilhouette(
    vp: SafeAvatarViewport,
    hairStyle: CharacterHairStyle,
    hairColor: Color,
    hairHighlight: Color,
) {
    val w = vp.widthPx
    when (hairStyle) {
        CharacterHairStyle.FEMALE_LAYERED_SHOULDER_WAVES -> {
            // Flowing layered shoulder-length waves framing neck and draping onto blazer lapels
            val waves = Path().apply {
                moveTo(vp.x(0.24f), vp.y(0.26f))
                cubicTo(vp.x(0.16f), vp.y(0.38f), vp.x(0.17f), vp.y(0.56f), vp.x(0.22f), vp.y(0.71f))
                cubicTo(vp.x(0.27f), vp.y(0.75f), vp.x(0.34f), vp.y(0.72f), vp.x(0.37f), vp.y(0.63f))
                lineTo(vp.x(0.63f), vp.y(0.63f))
                cubicTo(vp.x(0.66f), vp.y(0.72f), vp.x(0.73f), vp.y(0.75f), vp.x(0.78f), vp.y(0.71f))
                cubicTo(vp.x(0.83f), vp.y(0.56f), vp.x(0.84f), vp.y(0.38f), vp.x(0.76f), vp.y(0.26f))
                cubicTo(vp.x(0.68f), vp.y(0.11f), vp.x(0.32f), vp.y(0.11f), vp.x(0.24f), vp.y(0.26f))
                close()
            }
            drawPath(path = waves, color = hairColor)

            // Soft layered S-wave sheen highlights on left and right tresses
            val leftSheen = Path().apply {
                moveTo(vp.x(0.23f), vp.y(0.38f))
                cubicTo(vp.x(0.19f), vp.y(0.48f), vp.x(0.25f), vp.y(0.58f), vp.x(0.23f), vp.y(0.67f))
            }
            val rightSheen = Path().apply {
                moveTo(vp.x(0.77f), vp.y(0.38f))
                cubicTo(vp.x(0.81f), vp.y(0.48f), vp.x(0.75f), vp.y(0.58f), vp.x(0.77f), vp.y(0.67f))
            }
            drawPath(
                path = leftSheen,
                color = hairHighlight.copy(alpha = 0.55f),
                style = Stroke(width = w * 0.018f, cap = StrokeCap.Round),
            )
            drawPath(
                path = rightSheen,
                color = hairHighlight.copy(alpha = 0.55f),
                style = Stroke(width = w * 0.018f, cap = StrokeCap.Round),
            )
        }

        CharacterHairStyle.FEMALE_SLEEK_EXECUTIVE_LOW_BUN -> {
            // Sleek low executive chignon bun nestled gracefully at the lower nape
            drawCircle(
                color = shadeColor(hairColor, 0.85f),
                radius = w * 0.115f,
                center = vp.pt(0.64f, 0.49f),
            )
            drawArc(
                color = hairHighlight.copy(alpha = 0.50f),
                startAngle = -55f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = vp.pt(0.56f, 0.41f),
                size = Size(w * 0.15f, w * 0.15f),
                style = Stroke(width = w * 0.016f, cap = StrokeCap.Round),
            )
            // Smooth crown cradle behind ears
            val crownBack = Path().apply {
                moveTo(vp.x(0.26f), vp.y(0.34f))
                cubicTo(vp.x(0.25f), vp.y(0.12f), vp.x(0.75f), vp.y(0.12f), vp.x(0.74f), vp.y(0.34f))
                cubicTo(vp.x(0.73f), vp.y(0.48f), vp.x(0.27f), vp.y(0.48f), vp.x(0.26f), vp.y(0.34f))
                close()
            }
            drawPath(path = crownBack, color = hairColor)
        }

        CharacterHairStyle.FEMALE_ANGLED_SLEEK_BOB -> {
            // Chin-to-collarbone angled sleek executive bob curving inward cleanly
            val bob = Path().apply {
                moveTo(vp.x(0.24f), vp.y(0.26f))
                cubicTo(vp.x(0.19f), vp.y(0.40f), vp.x(0.21f), vp.y(0.55f), vp.x(0.31f), vp.y(0.62f))
                lineTo(vp.x(0.69f), vp.y(0.62f))
                cubicTo(vp.x(0.79f), vp.y(0.55f), vp.x(0.81f), vp.y(0.40f), vp.x(0.76f), vp.y(0.26f))
                cubicTo(vp.x(0.69f), vp.y(0.11f), vp.x(0.31f), vp.y(0.11f), vp.x(0.24f), vp.y(0.26f))
                close()
            }
            drawPath(path = bob, color = hairColor)
        }

        else -> Unit
    }
}

/**
 * Draws gender-proportioned neck, tailored corporate blazer silhouette, lapels, shirts/blouses, and ties.
 */
private fun DrawScope.drawCorporateTorsoAndNeck(
    vp: SafeAvatarViewport,
    gender: CharacterGender,
    attireStyle: CorporateAttireStyle,
    blazerColor: Color,
    blazerShadow: Color,
    blazerLapel: Color,
    innerGarmentColor: Color,
    secondaryAccent: Color,
    skinTone: Color,
    skinShadow: Color,
) {
    val w = vp.widthPx
    val isMale = gender == CharacterGender.MALE

    // 1. Tailored corporate blazer torso with structured shoulders & clean waist silhouette
    val shoulderLeft = if (isMale) 0.13f else 0.18f
    val shoulderRight = if (isMale) 0.87f else 0.82f
    val waistLeft = if (isMale) 0.17f else 0.21f
    val waistRight = if (isMale) 0.83f else 0.79f
    val shoulderSlopeY = if (isMale) 0.67f else 0.685f

    val jacketPath = Path().apply {
        moveTo(vp.x(0.39f), vp.y(0.61f))
        cubicTo(
            vp.x(0.26f),
            vp.y(0.62f),
            vp.x(shoulderLeft + 0.02f),
            vp.y(0.635f),
            vp.x(shoulderLeft),
            vp.y(shoulderSlopeY),
        )
        cubicTo(
            vp.x(shoulderLeft - 0.02f),
            vp.y(0.77f),
            vp.x(waistLeft - 0.01f),
            vp.y(0.89f),
            vp.x(waistLeft),
            vp.y(0.96f),
        )
        quadraticTo(vp.x(0.50f), vp.y(0.985f), vp.x(waistRight), vp.y(0.96f))
        cubicTo(
            vp.x(waistRight + 0.01f),
            vp.y(0.89f),
            vp.x(shoulderRight + 0.02f),
            vp.y(0.77f),
            vp.x(shoulderRight),
            vp.y(shoulderSlopeY),
        )
        cubicTo(
            vp.x(shoulderRight - 0.02f),
            vp.y(0.635f),
            vp.x(0.74f),
            vp.y(0.62f),
            vp.x(0.61f),
            vp.y(0.61f),
        )
        close()
    }
    drawPath(path = jacketPath, color = blazerColor)

    // Subtle lower-hem shading for 3D corporate tailoring
    val hemShade = Path().apply {
        moveTo(vp.x(waistLeft), vp.y(0.92f))
        quadraticTo(vp.x(0.50f), vp.y(0.955f), vp.x(waistRight), vp.y(0.92f))
        lineTo(vp.x(waistRight), vp.y(0.96f))
        quadraticTo(vp.x(0.50f), vp.y(0.985f), vp.x(waistLeft), vp.y(0.96f))
        close()
    }
    drawPath(path = hemShade, color = blazerShadow)

    // 2. Neck (structured thicker neck for Male; slender graceful neck for Female)
    val neckHalfW = if (isMale) 0.082f else 0.058f
    drawRoundRect(
        color = skinTone,
        topLeft = vp.pt(0.50f - neckHalfW, 0.525f),
        size = Size(w * (neckHalfW * 2f), vp.heightPx * 0.145f),
        cornerRadius = CornerRadius(w * 0.045f, w * 0.045f),
    )
    // Soft under-chin cast shadow on upper neck
    drawArc(
        color = skinShadow,
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = vp.pt(0.50f - neckHalfW, 0.525f),
        size = Size(w * (neckHalfW * 2f), vp.heightPx * 0.065f),
    )

    // 3. Attire-specific shirt/blouse V-opening, collared wings, ties, and curved blazer lapels
    when (attireStyle) {
        CorporateAttireStyle.MALE_NAVY_TIE_BLAZER,
        CorporateAttireStyle.MALE_CHARCOAL_TIE_BLAZER -> {
            // Crisp white dress shirt V-placket
            val shirtV = Path().apply {
                moveTo(vp.x(0.395f), vp.y(0.61f))
                lineTo(vp.x(0.50f), vp.y(0.88f))
                lineTo(vp.x(0.605f), vp.y(0.61f))
                close()
            }
            drawPath(path = shirtV, color = Color(0xFFF8FAFC))

            // Silk executive tie (knot + tapered blade)
            val tieKnot = Path().apply {
                moveTo(vp.x(0.472f), vp.y(0.648f))
                lineTo(vp.x(0.528f), vp.y(0.648f))
                lineTo(vp.x(0.516f), vp.y(0.692f))
                lineTo(vp.x(0.484f), vp.y(0.692f))
                close()
            }
            val tieBlade = Path().apply {
                moveTo(vp.x(0.484f), vp.y(0.692f))
                lineTo(vp.x(0.516f), vp.y(0.692f))
                lineTo(vp.x(0.528f), vp.y(0.835f))
                lineTo(vp.x(0.50f), vp.y(0.88f))
                lineTo(vp.x(0.472f), vp.y(0.835f))
                close()
            }
            drawPath(path = tieBlade, color = innerGarmentColor)
            drawPath(path = tieKnot, color = shadeColor(innerGarmentColor, 0.84f))

            // Subtle diagonal silk tie highlight stripe
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = vp.pt(0.482f, 0.745f),
                end = vp.pt(0.520f, 0.775f),
                strokeWidth = w * 0.013f,
                cap = StrokeCap.Round,
            )

            // Crisp white pointed shirt collar wings
            val leftCollar = Path().apply {
                moveTo(vp.x(0.415f), vp.y(0.595f))
                lineTo(vp.x(0.50f), vp.y(0.650f))
                lineTo(vp.x(0.452f), vp.y(0.688f))
                lineTo(vp.x(0.398f), vp.y(0.625f))
                close()
            }
            val rightCollar = Path().apply {
                moveTo(vp.x(0.585f), vp.y(0.595f))
                lineTo(vp.x(0.50f), vp.y(0.650f))
                lineTo(vp.x(0.548f), vp.y(0.688f))
                lineTo(vp.x(0.602f), vp.y(0.625f))
                close()
            }
            drawPath(path = leftCollar, color = Color.White)
            drawPath(path = rightCollar, color = Color.White)

            // Curved notched masculine blazer lapels
            drawMaleNotchedLapels(vp = vp, lapelColor = blazerLapel, lapelPinColor = secondaryAccent)
        }

        CorporateAttireStyle.MALE_TEAL_OPEN_COLLAR_BLAZER -> {
            // Crisp open-collar white dress shirt V
            val shirtV = Path().apply {
                moveTo(vp.x(0.40f), vp.y(0.61f))
                lineTo(vp.x(0.50f), vp.y(0.85f))
                lineTo(vp.x(0.60f), vp.y(0.61f))
                close()
            }
            drawPath(path = shirtV, color = innerGarmentColor)

            // Open V-neck skin triangle at top of dress shirt
            val skinV = Path().apply {
                moveTo(vp.x(0.455f), vp.y(0.615f))
                lineTo(vp.x(0.50f), vp.y(0.685f))
                lineTo(vp.x(0.545f), vp.y(0.615f))
                close()
            }
            drawPath(path = skinV, color = skinTone)

            // Crisp open shirt collar wings
            val leftOpenCollar = Path().apply {
                moveTo(vp.x(0.418f), vp.y(0.598f))
                lineTo(vp.x(0.468f), vp.y(0.655f))
                lineTo(vp.x(0.432f), vp.y(0.685f))
                lineTo(vp.x(0.396f), vp.y(0.625f))
                close()
            }
            val rightOpenCollar = Path().apply {
                moveTo(vp.x(0.582f), vp.y(0.598f))
                lineTo(vp.x(0.532f), vp.y(0.655f))
                lineTo(vp.x(0.568f), vp.y(0.685f))
                lineTo(vp.x(0.604f), vp.y(0.625f))
                close()
            }
            drawPath(path = leftOpenCollar, color = Color.White)
            drawPath(path = rightOpenCollar, color = Color.White)

            drawMaleNotchedLapels(vp = vp, lapelColor = blazerLapel, lapelPinColor = secondaryAccent)
        }

        CorporateAttireStyle.FEMALE_BURGUNDY_VBLOUSE_BLAZER,
        CorporateAttireStyle.FEMALE_PLUM_VBLOUSE_BLAZER -> {
            // Soft silk V-neck blouse + graceful feminine neckline skin V
            val blouseV = Path().apply {
                moveTo(vp.x(0.395f), vp.y(0.62f))
                lineTo(vp.x(0.50f), vp.y(0.88f))
                lineTo(vp.x(0.605f), vp.y(0.62f))
                close()
            }
            drawPath(path = blouseV, color = innerGarmentColor)

            val neckSkinV = Path().apply {
                moveTo(vp.x(0.435f), vp.y(0.615f))
                quadraticTo(vp.x(0.50f), vp.y(0.715f), vp.x(0.565f), vp.y(0.615f))
                close()
            }
            drawPath(path = neckSkinV, color = skinTone)

            // Delicate minimalist pendant / collar bar
            drawArc(
                color = secondaryAccent.copy(alpha = 0.85f),
                startAngle = 25f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = vp.pt(0.445f, 0.625f),
                size = Size(w * 0.11f, vp.heightPx * 0.065f),
                style = Stroke(width = w * 0.011f, cap = StrokeCap.Round),
            )
            drawCircle(
                color = secondaryAccent,
                radius = w * 0.014f,
                center = vp.pt(0.50f, 0.692f),
            )

            drawFemaleSculptedLapels(vp = vp, lapelColor = blazerLapel)
        }

        CorporateAttireStyle.FEMALE_SAPPHIRE_KURTI_BLAZER -> {
            // Smart modern formal notched kurti inner tunic with fine gold neckline trim
            val kurtiFront = Path().apply {
                moveTo(vp.x(0.40f), vp.y(0.615f))
                lineTo(vp.x(0.50f), vp.y(0.89f))
                lineTo(vp.x(0.60f), vp.y(0.615f))
                close()
            }
            drawPath(path = kurtiFront, color = innerGarmentColor)

            // Mandarin/kurti V-slit at collarbone
            val slitV = Path().apply {
                moveTo(vp.x(0.465f), vp.y(0.615f))
                lineTo(vp.x(0.50f), vp.y(0.695f))
                lineTo(vp.x(0.535f), vp.y(0.615f))
                close()
            }
            drawPath(path = slitV, color = skinTone)
            drawLine(
                color = secondaryAccent,
                start = vp.pt(0.465f, 0.62f),
                end = vp.pt(0.50f, 0.70f),
                strokeWidth = w * 0.013f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = secondaryAccent,
                start = vp.pt(0.535f, 0.62f),
                end = vp.pt(0.50f, 0.70f),
                strokeWidth = w * 0.013f,
                cap = StrokeCap.Round,
            )

            drawFemaleSculptedLapels(vp = vp, lapelColor = blazerLapel)
        }
    }
}

/**
 * Draws structured notched blazer lapels + subtle lapel pin for male corporate blazers.
 */
private fun DrawScope.drawMaleNotchedLapels(
    vp: SafeAvatarViewport,
    lapelColor: Color,
    lapelPinColor: Color,
) {
    val leftLapel = Path().apply {
        moveTo(vp.x(0.395f), vp.y(0.612f))
        lineTo(vp.x(0.335f), vp.y(0.695f))
        lineTo(vp.x(0.365f), vp.y(0.705f))
        lineTo(vp.x(0.345f), vp.y(0.735f))
        lineTo(vp.x(0.50f), vp.y(0.885f))
        lineTo(vp.x(0.435f), vp.y(0.675f))
        close()
    }
    val rightLapel = Path().apply {
        moveTo(vp.x(0.605f), vp.y(0.612f))
        lineTo(vp.x(0.665f), vp.y(0.695f))
        lineTo(vp.x(0.635f), vp.y(0.705f))
        lineTo(vp.x(0.655f), vp.y(0.735f))
        lineTo(vp.x(0.50f), vp.y(0.885f))
        lineTo(vp.x(0.565f), vp.y(0.675f))
        close()
    }
    drawPath(path = leftLapel, color = lapelColor)
    drawPath(path = rightLapel, color = lapelColor)

    // Subtle executive lapel pin + pocket square trim
    drawCircle(
        color = lapelPinColor,
        radius = vp.widthPx * 0.013f,
        center = vp.pt(0.615f, 0.745f),
    )
    drawLine(
        color = Color.White.copy(alpha = 0.85f),
        start = vp.pt(0.61f, 0.815f),
        end = vp.pt(0.69f, 0.808f),
        strokeWidth = vp.widthPx * 0.016f,
        cap = StrokeCap.Round,
    )
}

/**
 * Draws smooth curved shawl/tailored women's blazer lapels.
 */
private fun DrawScope.drawFemaleSculptedLapels(
    vp: SafeAvatarViewport,
    lapelColor: Color,
) {
    val leftLapel = Path().apply {
        moveTo(vp.x(0.405f), vp.y(0.615f))
        cubicTo(vp.x(0.345f), vp.y(0.675f), vp.x(0.365f), vp.y(0.775f), vp.x(0.50f), vp.y(0.885f))
        cubicTo(vp.x(0.435f), vp.y(0.785f), vp.x(0.425f), vp.y(0.685f), vp.x(0.432f), vp.y(0.625f))
        close()
    }
    val rightLapel = Path().apply {
        moveTo(vp.x(0.595f), vp.y(0.615f))
        cubicTo(vp.x(0.655f), vp.y(0.675f), vp.x(0.635f), vp.y(0.775f), vp.x(0.50f), vp.y(0.885f))
        cubicTo(vp.x(0.565f), vp.y(0.785f), vp.x(0.575f), vp.y(0.685f), vp.x(0.568f), vp.y(0.625f))
        close()
    }
    drawPath(path = leftLapel, color = lapelColor)
    drawPath(path = rightLapel, color = lapelColor)
}

/**
 * Draws clean tailored side sleeves for CharacterArmPose.RESTING so borderless avatars look complete.
 */
private fun DrawScope.drawRestingBlazerArms(
    vp: SafeAvatarViewport,
    gender: CharacterGender,
    blazerColor: Color,
    blazerShadow: Color,
) {
    val armW = if (gender == CharacterGender.MALE) vp.widthPx * 0.095f else vp.widthPx * 0.082f
    val leftShoulderX = if (gender == CharacterGender.MALE) 0.145f else 0.195f
    val rightShoulderX = if (gender == CharacterGender.MALE) 0.855f else 0.805f

    drawLine(
        color = blazerShadow,
        start = vp.pt(leftShoulderX + 0.02f, 0.70f),
        end = vp.pt(leftShoulderX + 0.03f, 0.93f),
        strokeWidth = armW,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = blazerColor,
        start = vp.pt(leftShoulderX, 0.69f),
        end = vp.pt(leftShoulderX + 0.015f, 0.93f),
        strokeWidth = armW * 0.92f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = blazerShadow,
        start = vp.pt(rightShoulderX - 0.02f, 0.70f),
        end = vp.pt(rightShoulderX - 0.03f, 0.93f),
        strokeWidth = armW,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = blazerColor,
        start = vp.pt(rightShoulderX, 0.69f),
        end = vp.pt(rightShoulderX - 0.015f, 0.93f),
        strokeWidth = armW * 0.92f,
        cap = StrokeCap.Round,
    )
}

/**
 * Draws ears, minimalist corporate earrings, and gender-distinct Bezier head/jaw contours:
 * - MALE: Structured temples, strong cheekbones, angular jaw corners, and squared chin.
 * - FEMALE: Smooth sculpted cheek curves tapering gracefully to a soft oval chin + warm blush.
 */
private fun DrawScope.drawEarsAndSculptedHead(
    vp: SafeAvatarViewport,
    gender: CharacterGender,
    earringStyle: EarringStyle,
    skinTone: Color,
    skinShadow: Color,
    skinHighlight: Color,
) {
    val w = vp.widthPx
    val isMale = gender == CharacterGender.MALE
    val leftEarX = if (isMale) 0.275f else 0.295f
    val rightEarX = if (isMale) 0.725f else 0.705f

    // Ears + inner ear contour
    drawCircle(color = skinShadow, radius = w * 0.048f, center = vp.pt(leftEarX, 0.40f))
    drawCircle(color = skinShadow, radius = w * 0.048f, center = vp.pt(rightEarX, 0.40f))
    drawCircle(color = skinTone, radius = w * 0.034f, center = vp.pt(leftEarX + 0.008f, 0.40f))
    drawCircle(color = skinTone, radius = w * 0.034f, center = vp.pt(rightEarX - 0.008f, 0.40f))

    // Sculpted Bezier head & jawline
    val headPath = Path().apply {
        if (isMale) {
            // Structured masculine cranium + angular jaw corners + squared chin
            moveTo(vp.x(0.50f), vp.y(0.16f))
            cubicTo(vp.x(0.68f), vp.y(0.16f), vp.x(0.725f), vp.y(0.26f), vp.x(0.715f), vp.y(0.39f))
            cubicTo(vp.x(0.710f), vp.y(0.465f), vp.x(0.690f), vp.y(0.505f), vp.x(0.645f), vp.y(0.535f))
            cubicTo(vp.x(0.595f), vp.y(0.562f), vp.x(0.555f), vp.y(0.568f), vp.x(0.50f), vp.y(0.568f))
            cubicTo(vp.x(0.445f), vp.y(0.568f), vp.x(0.405f), vp.y(0.562f), vp.x(0.355f), vp.y(0.535f))
            cubicTo(vp.x(0.310f), vp.y(0.505f), vp.x(0.290f), vp.y(0.465f), vp.x(0.285f), vp.y(0.39f))
            cubicTo(vp.x(0.275f), vp.y(0.26f), vp.x(0.32f), vp.y(0.16f), vp.x(0.50f), vp.y(0.16f))
            close()
        } else {
            // Softly sculpted oval/heart feminine face contour
            moveTo(vp.x(0.50f), vp.y(0.175f))
            cubicTo(vp.x(0.665f), vp.y(0.175f), vp.x(0.708f), vp.y(0.275f), vp.x(0.695f), vp.y(0.395f))
            cubicTo(vp.x(0.685f), vp.y(0.480f), vp.x(0.615f), vp.y(0.555f), vp.x(0.50f), vp.y(0.558f))
            cubicTo(vp.x(0.385f), vp.y(0.555f), vp.x(0.315f), vp.y(0.480f), vp.x(0.305f), vp.y(0.395f))
            cubicTo(vp.x(0.292f), vp.y(0.275f), vp.x(0.335f), vp.y(0.175f), vp.x(0.50f), vp.y(0.175f))
            close()
        }
    }
    drawPath(path = headPath, color = skinTone)

    // Subtle forehead/cheekbone soft highlight for polished depth
    drawCircle(
        color = skinHighlight.copy(alpha = 0.26f),
        radius = w * 0.085f,
        center = vp.pt(0.46f, 0.30f),
    )

    // Warm natural blush (stronger for female personas, very subtle warmth for male)
    val blushAlpha = if (isMale) 0.08f else 0.18f
    drawCircle(
        color = Color(0xFFE15B64).copy(alpha = blushAlpha),
        radius = w * 0.042f,
        center = vp.pt(0.365f, 0.445f),
    )
    drawCircle(
        color = Color(0xFFE15B64).copy(alpha = blushAlpha),
        radius = w * 0.042f,
        center = vp.pt(0.635f, 0.445f),
    )

    // Minimalist stud earrings (Gold or Pearl) on earlobes
    when (earringStyle) {
        EarringStyle.NONE -> Unit
        EarringStyle.MINIMALIST_GOLD_STUDS -> {
            val gold = Color(0xFFF59E0B)
            drawCircle(color = gold, radius = w * 0.020f, center = vp.pt(leftEarX - 0.004f, 0.438f))
            drawCircle(color = gold, radius = w * 0.020f, center = vp.pt(rightEarX + 0.004f, 0.438f))
            drawCircle(color = Color.White, radius = w * 0.007f, center = vp.pt(leftEarX - 0.008f, 0.433f))
            drawCircle(color = Color.White, radius = w * 0.007f, center = vp.pt(rightEarX, 0.433f))
        }
        EarringStyle.MINIMALIST_PEARL_STUDS -> {
            val pearl = Color(0xFFF8FAFC)
            drawCircle(color = Color(0xFF94A3B8), radius = w * 0.021f, center = vp.pt(leftEarX - 0.004f, 0.438f))
            drawCircle(color = Color(0xFF94A3B8), radius = w * 0.021f, center = vp.pt(rightEarX + 0.004f, 0.438f))
            drawCircle(color = pearl, radius = w * 0.018f, center = vp.pt(leftEarX - 0.004f, 0.437f))
            drawCircle(color = pearl, radius = w * 0.018f, center = vp.pt(rightEarX + 0.004f, 0.437f))
        }
    }
}

/**
 * Draws nose contour, Rohan's contoured executive beard, all 6 smooth Bezier front hairstyles,
 * Ananya's delicate bindi, and Naina/Rohan's modern eyewear.
 */
private fun DrawScope.drawFrontHairBeardAndEyewear(
    vp: SafeAvatarViewport,
    gender: CharacterGender,
    style: com.speakstreak.app.model.CharacterVisualStyle,
    hairColor: Color,
    hairHighlight: Color,
    skinShadow: Color,
) {
    val w = vp.widthPx

    // Refined sculpted nose bridge + tip curve
    val nosePath = Path().apply {
        moveTo(vp.x(0.498f), vp.y(0.382f))
        quadraticTo(vp.x(0.482f), vp.y(0.440f), vp.x(0.506f), vp.y(0.450f))
    }
    drawPath(
        path = nosePath,
        color = skinShadow,
        style = Stroke(width = if (gender == CharacterGender.MALE) w * 0.020f else w * 0.016f, cap = StrokeCap.Round),
    )

    // Executive contoured beard & mustache (Rohan)
    if (style.facialHairStyle == FacialHairStyle.EXECUTIVE_TRIMMED_BEARD) {
        val beardColor = hairColor.copy(alpha = 0.86f)
        val jawBeard = Path().apply {
            moveTo(vp.x(0.292f), vp.y(0.415f))
            cubicTo(vp.x(0.300f), vp.y(0.490f), vp.x(0.365f), vp.y(0.530f), vp.x(0.50f), vp.y(0.534f))
            cubicTo(vp.x(0.635f), vp.y(0.530f), vp.x(0.700f), vp.y(0.490f), vp.x(0.708f), vp.y(0.415f))
            lineTo(vp.x(0.714f), vp.y(0.435f))
            cubicTo(vp.x(0.705f), vp.y(0.512f), vp.x(0.615f), vp.y(0.572f), vp.x(0.50f), vp.y(0.574f))
            cubicTo(vp.x(0.385f), vp.y(0.572f), vp.x(0.295f), vp.y(0.512f), vp.x(0.286f), vp.y(0.435f))
            close()
        }
        drawPath(path = jawBeard, color = beardColor)

        // Neat executive mustache arch
        val mustache = Path().apply {
            moveTo(vp.x(0.425f), vp.y(0.486f))
            quadraticTo(vp.x(0.50f), vp.y(0.466f), vp.x(0.575f), vp.y(0.486f))
            quadraticTo(vp.x(0.50f), vp.y(0.480f), vp.x(0.425f), vp.y(0.486f))
            close()
        }
        drawPath(path = mustache, color = beardColor)
    }

    // Front Bezier Hairstyles
    when (style.hairStyle) {
        CharacterHairStyle.MALE_TEXTURED_SIDE_PART -> {
            // Neat side-parted swept quiff + tapered sideburns (Kabir)
            val hair = Path().apply {
                moveTo(vp.x(0.278f), vp.y(0.375f))
                lineTo(vp.x(0.268f), vp.y(0.275f))
                cubicTo(vp.x(0.268f), vp.y(0.135f), vp.x(0.42f), vp.y(0.095f), vp.x(0.58f), vp.y(0.115f))
                cubicTo(vp.x(0.70f), vp.y(0.130f), vp.x(0.745f), vp.y(0.215f), vp.x(0.728f), vp.y(0.375f))
                lineTo(vp.x(0.705f), vp.y(0.375f))
                lineTo(vp.x(0.698f), vp.y(0.275f))
                cubicTo(vp.x(0.63f), vp.y(0.215f), vp.x(0.47f), vp.y(0.235f), vp.x(0.365f), vp.y(0.245f))
                lineTo(vp.x(0.345f), vp.y(0.220f))
                lineTo(vp.x(0.302f), vp.y(0.285f))
                lineTo(vp.x(0.298f), vp.y(0.375f))
                close()
            }
            drawPath(path = hair, color = hairColor)
            // Glossy crown highlight curve
            val sheen = Path().apply {
                moveTo(vp.x(0.38f), vp.y(0.165f))
                quadraticTo(vp.x(0.53f), vp.y(0.135f), vp.x(0.65f), vp.y(0.195f))
            }
            drawPath(
                path = sheen,
                color = hairHighlight.copy(alpha = 0.55f),
                style = Stroke(width = w * 0.018f, cap = StrokeCap.Round),
            )
        }

        CharacterHairStyle.MALE_SWEPT_BACK_EXECUTIVE -> {
            // Sleek swept-back executive hair with clean temple fades (Rohan)
            val hair = Path().apply {
                moveTo(vp.x(0.282f), vp.y(0.385f))
                lineTo(vp.x(0.272f), vp.y(0.265f))
                cubicTo(vp.x(0.280f), vp.y(0.120f), vp.x(0.720f), vp.y(0.120f), vp.x(0.728f), vp.y(0.265f))
                lineTo(vp.x(0.718f), vp.y(0.385f))
                lineTo(vp.x(0.696f), vp.y(0.385f))
                lineTo(vp.x(0.690f), vp.y(0.265f))
                cubicTo(vp.x(0.62f), vp.y(0.215f), vp.x(0.38f), vp.y(0.215f), vp.x(0.310f), vp.y(0.265f))
                lineTo(vp.x(0.304f), vp.y(0.385f))
                close()
            }
            drawPath(path = hair, color = hairColor)
            val sheen = Path().apply {
                moveTo(vp.x(0.36f), vp.y(0.168f))
                quadraticTo(vp.x(0.50f), vp.y(0.138f), vp.x(0.64f), vp.y(0.168f))
            }
            drawPath(
                path = sheen,
                color = hairHighlight.copy(alpha = 0.50f),
                style = Stroke(width = w * 0.016f, cap = StrokeCap.Round),
            )
        }

        CharacterHairStyle.MALE_SHARP_SHORT_CROP -> {
            // Sharp short textured crop with crisp temple fade (Arjun)
            val crop = Path().apply {
                moveTo(vp.x(0.285f), vp.y(0.355f))
                lineTo(vp.x(0.278f), vp.y(0.255f))
                cubicTo(vp.x(0.295f), vp.y(0.135f), vp.x(0.705f), vp.y(0.135f), vp.x(0.722f), vp.y(0.255f))
                lineTo(vp.x(0.715f), vp.y(0.355f))
                lineTo(vp.x(0.696f), vp.y(0.355f))
                lineTo(vp.x(0.690f), vp.y(0.255f))
                quadraticTo(vp.x(0.50f), vp.y(0.230f), vp.x(0.310f), vp.y(0.255f))
                lineTo(vp.x(0.304f), vp.y(0.355f))
                close()
            }
            drawPath(path = crop, color = hairColor)
        }

        CharacterHairStyle.FEMALE_LAYERED_SHOULDER_WAVES -> {
            // Side-swept curved bangs framing forehead & cheekbones (Naina)
            val bangs = Path().apply {
                moveTo(vp.x(0.285f), vp.y(0.355f))
                cubicTo(vp.x(0.275f), vp.y(0.155f), vp.x(0.45f), vp.y(0.115f), vp.x(0.62f), vp.y(0.145f))
                cubicTo(vp.x(0.71f), vp.y(0.165f), vp.x(0.73f), vp.y(0.255f), vp.x(0.712f), vp.y(0.355f))
                cubicTo(vp.x(0.675f), vp.y(0.275f), vp.x(0.585f), vp.y(0.235f), vp.x(0.435f), vp.y(0.220f))
                cubicTo(vp.x(0.375f), vp.y(0.255f), vp.x(0.325f), vp.y(0.305f), vp.x(0.285f), vp.y(0.355f))
                close()
            }
            drawPath(path = bangs, color = hairColor)
            val bangSheen = Path().apply {
                moveTo(vp.x(0.44f), vp.y(0.168f))
                quadraticTo(vp.x(0.58f), vp.y(0.162f), vp.x(0.67f), vp.y(0.235f))
            }
            drawPath(
                path = bangSheen,
                color = hairHighlight.copy(alpha = 0.55f),
                style = Stroke(width = w * 0.016f, cap = StrokeCap.Round),
            )
        }

        CharacterHairStyle.FEMALE_SLEEK_EXECUTIVE_LOW_BUN -> {
            // Graceful center-side parted crown hair + delicate crimson bindi (Ananya)
            val partedFront = Path().apply {
                moveTo(vp.x(0.292f), vp.y(0.365f))
                cubicTo(vp.x(0.285f), vp.y(0.155f), vp.x(0.715f), vp.y(0.155f), vp.x(0.708f), vp.y(0.365f))
                cubicTo(vp.x(0.665f), vp.y(0.285f), vp.x(0.575f), vp.y(0.235f), vp.x(0.465f), vp.y(0.215f))
                cubicTo(vp.x(0.395f), vp.y(0.255f), vp.x(0.330f), vp.y(0.305f), vp.x(0.292f), vp.y(0.365f))
                close()
            }
            drawPath(path = partedFront, color = hairColor)
        }

        CharacterHairStyle.FEMALE_ANGLED_SLEEK_BOB -> {
            // Asymmetrical side-parted sleek bob sweep (Tara)
            val bobFront = Path().apply {
                moveTo(vp.x(0.282f), vp.y(0.385f))
                cubicTo(vp.x(0.268f), vp.y(0.145f), vp.x(0.52f), vp.y(0.115f), vp.x(0.718f), vp.y(0.265f))
                lineTo(vp.x(0.712f), vp.y(0.355f))
                cubicTo(vp.x(0.655f), vp.y(0.255f), vp.x(0.535f), vp.y(0.220f), vp.x(0.395f), vp.y(0.215f))
                cubicTo(vp.x(0.345f), vp.y(0.275f), vp.x(0.312f), vp.y(0.335f), vp.x(0.282f), vp.y(0.385f))
                close()
            }
            drawPath(path = bobFront, color = hairColor)
            val bobSheen = Path().apply {
                moveTo(vp.x(0.41f), vp.y(0.165f))
                quadraticTo(vp.x(0.56f), vp.y(0.158f), vp.x(0.66f), vp.y(0.235f))
            }
            drawPath(
                path = bobSheen,
                color = hairHighlight.copy(alpha = 0.60f),
                style = Stroke(width = w * 0.017f, cap = StrokeCap.Round),
            )
        }
    }

    // Delicate forehead bindi (Ananya)
    if (style.hasBindi) {
        drawCircle(
            color = Color(0xFFBE123C),
            radius = w * 0.013f,
            center = vp.pt(0.50f, 0.328f),
        )
    }

    // Executive Eyewear (Naina's thin gold geometric frames; Rohan's titanium rectangular frames)
    when (style.eyewearStyle) {
        EyewearStyle.NONE -> Unit
        EyewearStyle.MODERN_GOLD_GEOMETRIC -> {
            val goldFrame = Color(0xFFD97706)
            val stroke = Stroke(width = w * 0.017f)
            // Subtle warm lens tint + thin rounded-hex/geometric rims
            drawRoundRect(
                color = Color.White.copy(alpha = 0.12f),
                topLeft = vp.pt(0.332f, 0.342f),
                size = Size(w * 0.142f, vp.heightPx * 0.092f),
                cornerRadius = CornerRadius(w * 0.042f, w * 0.042f),
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.12f),
                topLeft = vp.pt(0.526f, 0.342f),
                size = Size(w * 0.142f, vp.heightPx * 0.092f),
                cornerRadius = CornerRadius(w * 0.042f, w * 0.042f),
            )
            drawRoundRect(
                color = goldFrame,
                topLeft = vp.pt(0.332f, 0.342f),
                size = Size(w * 0.142f, vp.heightPx * 0.092f),
                cornerRadius = CornerRadius(w * 0.042f, w * 0.042f),
                style = stroke,
            )
            drawRoundRect(
                color = goldFrame,
                topLeft = vp.pt(0.526f, 0.342f),
                size = Size(w * 0.142f, vp.heightPx * 0.092f),
                cornerRadius = CornerRadius(w * 0.042f, w * 0.042f),
                style = stroke,
            )
            drawLine(
                color = goldFrame,
                start = vp.pt(0.474f, 0.382f),
                end = vp.pt(0.526f, 0.382f),
                strokeWidth = w * 0.016f,
                cap = StrokeCap.Round,
            )
        }

        EyewearStyle.EXECUTIVE_TITANIUM_RECT -> {
            val titanium = Color(0xFF334155)
            val stroke = Stroke(width = w * 0.020f)
            drawRoundRect(
                color = Color.White.copy(alpha = 0.10f),
                topLeft = vp.pt(0.330f, 0.348f),
                size = Size(w * 0.145f, vp.heightPx * 0.082f),
                cornerRadius = CornerRadius(w * 0.024f, w * 0.024f),
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.10f),
                topLeft = vp.pt(0.525f, 0.348f),
                size = Size(w * 0.145f, vp.heightPx * 0.082f),
                cornerRadius = CornerRadius(w * 0.024f, w * 0.024f),
            )
            drawRoundRect(
                color = titanium,
                topLeft = vp.pt(0.330f, 0.348f),
                size = Size(w * 0.145f, vp.heightPx * 0.082f),
                cornerRadius = CornerRadius(w * 0.024f, w * 0.024f),
                style = stroke,
            )
            drawRoundRect(
                color = titanium,
                topLeft = vp.pt(0.525f, 0.348f),
                size = Size(w * 0.145f, vp.heightPx * 0.082f),
                cornerRadius = CornerRadius(w * 0.024f, w * 0.024f),
                style = stroke,
            )
            drawLine(
                color = titanium,
                start = vp.pt(0.475f, 0.382f),
                end = vp.pt(0.525f, 0.382f),
                strokeWidth = w * 0.018f,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Draws eyes (with natural blink, dual specular catchlights, and subtle eyelashes for female
 * characters), smooth curved eyebrows (confident executive arch, never blocky angry frowns), and
 * gender-appropriate natural lip/mouth shapes.
 */
private fun DrawScope.drawCorporateFaceFeatures(
    vp: SafeAvatarViewport,
    gender: CharacterGender,
    mood: CharacterMood,
    blinkProgress: Float,
    mouthOpenFraction: Float,
    lipColor: Color,
    secondaryAccent: Color,
) {
    val w = vp.widthPx
    val h = vp.heightPx
    val isFemale = gender == CharacterGender.FEMALE
    val eyeInk = Color(0xFF141B24)
    val leftEyeX = 0.405f
    val rightEyeX = 0.595f
    val eyeY = 0.388f

    // 1. Eyes + Eyelashes + Blink
    if (mood == CharacterMood.CHEERING) {
        val eyeStroke = Stroke(width = w * 0.024f, cap = StrokeCap.Round)
        drawArc(
            color = eyeInk,
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = vp.pt(leftEyeX - 0.042f, eyeY - 0.022f),
            size = Size(w * 0.084f, h * 0.058f),
            style = eyeStroke,
        )
        drawArc(
            color = eyeInk,
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = vp.pt(rightEyeX - 0.042f, eyeY - 0.022f),
            size = Size(w * 0.084f, h * 0.058f),
            style = eyeStroke,
        )
    } else if (blinkProgress > 0.65f) {
        // Gentle curved closed eyelid line
        val lidStroke = Stroke(width = w * 0.022f, cap = StrokeCap.Round)
        drawArc(
            color = eyeInk,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = vp.pt(leftEyeX - 0.038f, eyeY - 0.015f),
            size = Size(w * 0.076f, h * 0.032f),
            style = lidStroke,
        )
        drawArc(
            color = eyeInk,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = vp.pt(rightEyeX - 0.038f, eyeY - 0.015f),
            size = Size(w * 0.076f, h * 0.032f),
            style = lidStroke,
        )
    } else {
        // Subtle sclera white + dark espresso iris + dual specular catchlights
        drawCircle(color = Color.White.copy(alpha = 0.90f), radius = w * 0.035f, center = vp.pt(leftEyeX, eyeY))
        drawCircle(color = Color.White.copy(alpha = 0.90f), radius = w * 0.035f, center = vp.pt(rightEyeX, eyeY))
        drawCircle(color = eyeInk, radius = w * 0.027f, center = vp.pt(leftEyeX, eyeY))
        drawCircle(color = eyeInk, radius = w * 0.027f, center = vp.pt(rightEyeX, eyeY))

        drawCircle(color = Color.White, radius = w * 0.0105f, center = vp.pt(leftEyeX + 0.009f, eyeY - 0.009f))
        drawCircle(color = Color.White, radius = w * 0.0105f, center = vp.pt(rightEyeX + 0.009f, eyeY - 0.009f))
        drawCircle(color = Color.White.copy(alpha = 0.7f), radius = w * 0.005f, center = vp.pt(leftEyeX - 0.008f, eyeY + 0.009f))
        drawCircle(color = Color.White.copy(alpha = 0.7f), radius = w * 0.005f, center = vp.pt(rightEyeX - 0.008f, eyeY + 0.009f))

        // Subtle outer eyelash flicks for female professionals
        if (isFemale) {
            val lashStroke = Stroke(width = w * 0.016f, cap = StrokeCap.Round)
            val leftLash = Path().apply {
                moveTo(vp.x(leftEyeX + 0.030f), vp.y(eyeY - 0.018f))
                quadraticTo(vp.x(leftEyeX - 0.010f), vp.y(eyeY - 0.036f), vp.x(leftEyeX - 0.044f), vp.y(eyeY - 0.024f))
            }
            val rightLash = Path().apply {
                moveTo(vp.x(rightEyeX - 0.030f), vp.y(eyeY - 0.018f))
                quadraticTo(vp.x(rightEyeX + 0.010f), vp.y(eyeY - 0.036f), vp.x(rightEyeX + 0.044f), vp.y(eyeY - 0.024f))
            }
            drawPath(path = leftLash, color = eyeInk, style = lashStroke)
            drawPath(path = rightLash, color = eyeInk, style = lashStroke)
        }
    }

    // 2. Smooth Curved Bezier Eyebrows (refined arches for Female, structured arches for Male)
    val browWidth = if (isFemale) w * 0.018f else w * 0.025f
    val browStroke = Stroke(width = browWidth, cap = StrokeCap.Round)
    val leftBrow = Path()
    val rightBrow = Path()

    when (mood) {
        CharacterMood.SKEPTICAL -> {
            // Poised, confident single-raised executive brow (zero angry frown!)
            leftBrow.apply {
                moveTo(vp.x(leftEyeX - 0.045f), vp.y(eyeY - 0.056f))
                quadraticTo(vp.x(leftEyeX), vp.y(eyeY - 0.068f), vp.x(leftEyeX + 0.042f), vp.y(eyeY - 0.055f))
            }
            rightBrow.apply {
                moveTo(vp.x(rightEyeX - 0.040f), vp.y(eyeY - 0.062f))
                quadraticTo(vp.x(rightEyeX + 0.005f), vp.y(eyeY - 0.088f), vp.x(rightEyeX + 0.046f), vp.y(eyeY - 0.072f))
            }
        }
        CharacterMood.HAPPY, CharacterMood.CHEERING -> {
            leftBrow.apply {
                moveTo(vp.x(leftEyeX - 0.046f), vp.y(eyeY - 0.062f))
                quadraticTo(vp.x(leftEyeX), vp.y(eyeY - 0.084f), vp.x(leftEyeX + 0.042f), vp.y(eyeY - 0.065f))
            }
            rightBrow.apply {
                moveTo(vp.x(rightEyeX - 0.042f), vp.y(eyeY - 0.065f))
                quadraticTo(vp.x(rightEyeX), vp.y(eyeY - 0.084f), vp.x(rightEyeX + 0.046f), vp.y(eyeY - 0.062f))
            }
        }
        CharacterMood.NEUTRAL -> {
            leftBrow.apply {
                moveTo(vp.x(leftEyeX - 0.045f), vp.y(eyeY - 0.058f))
                quadraticTo(vp.x(leftEyeX), vp.y(eyeY - 0.074f), vp.x(leftEyeX + 0.042f), vp.y(eyeY - 0.058f))
            }
            rightBrow.apply {
                moveTo(vp.x(rightEyeX - 0.042f), vp.y(eyeY - 0.058f))
                quadraticTo(vp.x(rightEyeX), vp.y(eyeY - 0.074f), vp.x(rightEyeX + 0.045f), vp.y(eyeY - 0.058f))
            }
        }
    }
    drawPath(path = leftBrow, color = eyeInk, style = browStroke)
    drawPath(path = rightBrow, color = eyeInk, style = browStroke)

    // 3. Natural Lips & Dynamic Mouth (live TTS lip-sync when mouthOpenFraction > 0.08f)
    if (mouthOpenFraction > 0.08f) {
        val openFrac = mouthOpenFraction.coerceIn(0f, 1f)
        val mouthH = (h * 0.026f) + (h * 0.055f * openFrac)
        drawRoundRect(
            color = Color(0xFF6B1D2F),
            topLeft = vp.pt(0.440f, 0.482f),
            size = Size(w * 0.120f, mouthH),
            cornerRadius = CornerRadius(w * 0.055f, w * 0.055f),
        )
        drawRoundRect(
            color = Color.White,
            topLeft = vp.pt(0.452f, 0.484f),
            size = Size(w * 0.096f, h * 0.015f),
            cornerRadius = CornerRadius(3f, 3f),
        )
        if (isFemale) {
            drawRoundRect(
                color = lipColor,
                topLeft = vp.pt(0.436f, 0.480f),
                size = Size(w * 0.128f, mouthH + h * 0.005f),
                cornerRadius = CornerRadius(w * 0.058f, w * 0.058f),
                style = Stroke(width = w * 0.014f),
            )
        }
    } else {
        when (mood) {
            CharacterMood.NEUTRAL -> {
                drawSculptedSmile(vp = vp, lipColor = lipColor, isFemale = isFemale, smileDepth = 0.018f, widthHalf = 0.054f)
            }
            CharacterMood.SKEPTICAL -> {
                // Confident, poised asymmetric executive half-smile (never a frown)
                val confidentLip = Path().apply {
                    moveTo(vp.x(0.445f), vp.y(0.496f))
                    quadraticTo(vp.x(0.505f), vp.y(0.506f), vp.x(0.562f), vp.y(0.484f))
                }
                drawPath(
                    path = confidentLip,
                    color = lipColor,
                    style = Stroke(width = if (isFemale) w * 0.024f else w * 0.021f, cap = StrokeCap.Round),
                )
            }
            CharacterMood.HAPPY -> {
                drawSculptedSmile(vp = vp, lipColor = lipColor, isFemale = isFemale, smileDepth = 0.032f, widthHalf = 0.068f)
            }
            CharacterMood.CHEERING -> {
                val grin = Path().apply {
                    moveTo(vp.x(0.422f), vp.y(0.482f))
                    lineTo(vp.x(0.578f), vp.y(0.482f))
                    cubicTo(vp.x(0.572f), vp.y(0.535f), vp.x(0.428f), vp.y(0.535f), vp.x(0.422f), vp.y(0.482f))
                    close()
                }
                drawPath(path = grin, color = Color(0xFF7F1D2D))
                drawLine(
                    color = Color.White,
                    start = vp.pt(0.436f, 0.488f),
                    end = vp.pt(0.564f, 0.488f),
                    strokeWidth = h * 0.018f,
                    cap = StrokeCap.Round,
                )
                if (isFemale) {
                    drawPath(path = grin, color = lipColor, style = Stroke(width = w * 0.014f, join = StrokeJoin.Round))
                }
                // Subtle celebratory star accents inside safe viewport
                drawSparkleDiamond(center = vp.pt(0.11f, 0.18f), radius = w * 0.032f, color = secondaryAccent)
                drawSparkleDiamond(center = vp.pt(0.89f, 0.18f), radius = w * 0.026f, color = secondaryAccent)
            }
        }
    }
}

/**
 * Draws a warm sculpted closed smile with subtle lower-lip fullness for female personas.
 */
private fun DrawScope.drawSculptedSmile(
    vp: SafeAvatarViewport,
    lipColor: Color,
    isFemale: Boolean,
    smileDepth: Float,
    widthHalf: Float,
) {
    val w = vp.widthPx
    if (isFemale) {
        val fullLip = Path().apply {
            moveTo(vp.x(0.50f - widthHalf), vp.y(0.488f))
            quadraticTo(vp.x(0.50f), vp.y(0.488f + smileDepth * 0.65f), vp.x(0.50f + widthHalf), vp.y(0.488f))
            quadraticTo(vp.x(0.50f), vp.y(0.488f + smileDepth * 1.45f), vp.x(0.50f - widthHalf), vp.y(0.488f))
            close()
        }
        drawPath(path = fullLip, color = lipColor)
    }
    val smileLine = Path().apply {
        moveTo(vp.x(0.50f - widthHalf), vp.y(0.488f))
        quadraticTo(vp.x(0.50f), vp.y(0.488f + smileDepth), vp.x(0.50f + widthHalf), vp.y(0.488f))
    }
    drawPath(
        path = smileLine,
        color = shadeColor(lipColor, 0.78f),
        style = Stroke(width = w * 0.020f, cap = StrokeCap.Round),
    )
}

/**
 * Draws a crisp 4-point celebration sparkle inside the safe viewport.
 */
private fun DrawScope.drawSparkleDiamond(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path = path, color = color)
}

/**
 * Draws smooth articulated blazer sleeves, crisp white shirt cuffs, and sculpted palms/thumbs
 * across all active CharacterArmPose modes while keeping inactive arms tucked cleanly.
 */
private fun DrawScope.drawArticulatedCorporateArms(
    vp: SafeAvatarViewport,
    gender: CharacterGender,
    armPose: CharacterArmPose,
    gestureWave: Float,
    blazerColor: Color,
    blazerShadow: Color,
    secondaryAccent: Color,
    skinTone: Color,
    skinShadow: Color,
) {
    val isMale = gender == CharacterGender.MALE
    val armStroke = if (isMale) vp.widthPx * 0.098f else vp.widthPx * 0.084f
    val leftShoulder = vp.pt(if (isMale) 0.17f else 0.21f, 0.70f)
    val rightShoulder = vp.pt(if (isMale) 0.83f else 0.79f, 0.70f)

    // Helper for keeping the non-gesturing arm resting cleanly at the side
    fun drawLeftRestingArm() {
        drawLine(
            color = blazerShadow,
            start = Offset(leftShoulder.x + 2f, leftShoulder.y + 2f),
            end = vp.pt(if (isMale) 0.17f else 0.21f, 0.93f),
            strokeWidth = armStroke * 0.92f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = blazerColor,
            start = leftShoulder,
            end = vp.pt(if (isMale) 0.16f else 0.20f, 0.93f),
            strokeWidth = armStroke * 0.86f,
            cap = StrokeCap.Round,
        )
    }

    fun drawRightRestingArm() {
        drawLine(
            color = blazerShadow,
            start = Offset(rightShoulder.x - 2f, rightShoulder.y + 2f),
            end = vp.pt(if (isMale) 0.83f else 0.79f, 0.93f),
            strokeWidth = armStroke * 0.92f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = blazerColor,
            start = rightShoulder,
            end = vp.pt(if (isMale) 0.84f else 0.80f, 0.93f),
            strokeWidth = armStroke * 0.86f,
            cap = StrokeCap.Round,
        )
    }

    when (armPose) {
        CharacterArmPose.RESTING -> Unit

        CharacterArmPose.WAVE -> {
            drawLeftRestingArm()
            val elbow = vp.pt(0.91f, 0.56f)
            val hand = vp.pt(0.89f + (0.055f * gestureWave), 0.31f)
            drawTailoredLimbAndHand(
                shoulder = rightShoulder,
                elbow = elbow,
                wrist = hand,
                armStroke = armStroke,
                blazerColor = blazerColor,
                blazerShadow = blazerShadow,
                skinTone = skinTone,
                skinShadow = skinShadow,
                thumbSide = -1f,
            )
        }

        CharacterArmPose.LISTENING_EAR -> {
            drawLeftRestingArm()
            val pulse = gestureWave * 0.025f
            val elbow = vp.pt(0.92f, 0.56f)
            val earWrist = vp.pt(0.77f + pulse, 0.405f)
            drawTailoredLimbAndHand(
                shoulder = rightShoulder,
                elbow = elbow,
                wrist = earWrist,
                armStroke = armStroke,
                blazerColor = blazerColor,
                blazerShadow = blazerShadow,
                skinTone = skinTone,
                skinShadow = skinShadow,
                thumbSide = -1f,
            )
            // Crisp sound-wave arc beside cupped ear (inside safe viewport)
            drawArc(
                color = secondaryAccent.copy(alpha = 0.82f),
                startAngle = -42f,
                sweepAngle = 84f,
                useCenter = false,
                topLeft = vp.pt(0.79f + pulse, 0.315f),
                size = Size(vp.widthPx * 0.14f, vp.heightPx * 0.17f),
                style = Stroke(width = vp.widthPx * 0.022f, cap = StrokeCap.Round),
            )
        }

        CharacterArmPose.SPEAKING_PALM -> {
            drawLeftRestingArm()
            val elbow = vp.pt(0.88f, 0.66f)
            val palm = vp.pt(0.91f + (0.03f * gestureWave), 0.52f - (0.028f * gestureWave))
            drawTailoredLimbAndHand(
                shoulder = rightShoulder,
                elbow = elbow,
                wrist = palm,
                armStroke = armStroke,
                blazerColor = blazerColor,
                blazerShadow = blazerShadow,
                skinTone = skinTone,
                skinShadow = skinShadow,
                thumbSide = -1f,
            )
        }

        CharacterArmPose.THINKING_CHIN -> {
            drawLeftRestingArm()
            val elbow = vp.pt(0.79f, 0.72f)
            val chinHand = vp.pt(0.555f, 0.565f)
            drawTailoredLimbAndHand(
                shoulder = rightShoulder,
                elbow = elbow,
                wrist = chinHand,
                armStroke = armStroke * 0.90f,
                blazerColor = blazerColor,
                blazerShadow = blazerShadow,
                skinTone = skinTone,
                skinShadow = skinShadow,
                thumbSide = 1f,
            )
        }

        CharacterArmPose.CELEBRATE_DOUBLE_UP -> {
            val lift = gestureWave * 0.035f
            drawTailoredLimbAndHand(
                shoulder = leftShoulder,
                elbow = vp.pt(0.08f, 0.52f),
                wrist = vp.pt(0.11f, 0.25f - lift),
                armStroke = armStroke * 0.92f,
                blazerColor = blazerColor,
                blazerShadow = blazerShadow,
                skinTone = skinTone,
                skinShadow = skinShadow,
                thumbSide = 1f,
            )
            drawTailoredLimbAndHand(
                shoulder = rightShoulder,
                elbow = vp.pt(0.92f, 0.52f),
                wrist = vp.pt(0.89f, 0.25f - lift),
                armStroke = armStroke * 0.92f,
                blazerColor = blazerColor,
                blazerShadow = blazerShadow,
                skinTone = skinTone,
                skinShadow = skinShadow,
                thumbSide = -1f,
            )
        }

        CharacterArmPose.APPLAUSE_CLAP -> {
            val clapGap = 0.032f + (0.028f * abs(gestureWave))
            val leftClap = vp.pt(0.50f - clapGap, 0.70f)
            val rightClap = vp.pt(0.50f + clapGap, 0.70f)
            drawTailoredLimbAndHand(
                shoulder = leftShoulder,
                elbow = vp.pt(0.24f, 0.81f),
                wrist = leftClap,
                armStroke = armStroke * 0.88f,
                blazerColor = blazerColor,
                blazerShadow = blazerShadow,
                skinTone = skinTone,
                skinShadow = skinShadow,
                thumbSide = -1f,
            )
            drawTailoredLimbAndHand(
                shoulder = rightShoulder,
                elbow = vp.pt(0.76f, 0.81f),
                wrist = rightClap,
                armStroke = armStroke * 0.88f,
                blazerColor = blazerColor,
                blazerShadow = blazerShadow,
                skinTone = skinTone,
                skinShadow = skinShadow,
                thumbSide = 1f,
            )
        }

        CharacterArmPose.COACHING_NUDGE -> {
            drawRightRestingArm()
            val elbow = vp.pt(0.11f, 0.66f)
            val hand = vp.pt(0.13f + (0.028f * gestureWave), 0.52f)
            drawTailoredLimbAndHand(
                shoulder = leftShoulder,
                elbow = elbow,
                wrist = hand,
                armStroke = armStroke * 0.92f,
                blazerColor = blazerColor,
                blazerShadow = blazerShadow,
                skinTone = skinTone,
                skinShadow = skinShadow,
                thumbSide = 1f,
            )
        }
    }
}

/**
 * Draws a smooth two-segment tailored blazer sleeve, crisp white shirt cuff peek at the wrist,
 * and an oriented sculpted palm + thumb silhouette.
 */
private fun DrawScope.drawTailoredLimbAndHand(
    shoulder: Offset,
    elbow: Offset,
    wrist: Offset,
    armStroke: Float,
    blazerColor: Color,
    blazerShadow: Color,
    skinTone: Color,
    skinShadow: Color,
    thumbSide: Float,
) {
    // Upper & forearm subtle shadow pass
    drawLine(
        color = blazerShadow,
        start = Offset(shoulder.x, shoulder.y + 1.5f),
        end = Offset(elbow.x, elbow.y + 1.5f),
        strokeWidth = armStroke,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = blazerShadow,
        start = Offset(elbow.x, elbow.y + 1.5f),
        end = Offset(wrist.x, wrist.y + 1.5f),
        strokeWidth = armStroke * 0.86f,
        cap = StrokeCap.Round,
    )

    // Upper & forearm tailored sleeve pass
    drawLine(
        color = blazerColor,
        start = shoulder,
        end = elbow,
        strokeWidth = armStroke * 0.94f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = blazerColor,
        start = elbow,
        end = wrist,
        strokeWidth = armStroke * 0.82f,
        cap = StrokeCap.Round,
    )

    // Crisp white corporate shirt/blouse cuff band right behind the wrist
    val angleRad = atan2(wrist.y - elbow.y, wrist.x - elbow.x)
    val angleDeg = Math.toDegrees(angleRad.toDouble()).toFloat()
    val cuffCenter = Offset(
        x = wrist.x - cos(angleRad) * (armStroke * 0.22f),
        y = wrist.y - sin(angleRad) * (armStroke * 0.22f),
    )
    drawCircle(
        color = Color(0xFFF8FAFC),
        radius = armStroke * 0.43f,
        center = cuffCenter,
    )

    // Oriented sculpted Bezier hand palm + thumb
    val palmCenter = Offset(
        x = wrist.x + cos(angleRad) * (armStroke * 0.34f),
        y = wrist.y + sin(angleRad) * (armStroke * 0.34f),
    )
    withTransform({
        rotate(degrees = angleDeg + 90f, pivot = palmCenter)
    }) {
        val r = armStroke * 0.50f
        drawRoundRect(
            color = skinShadow,
            topLeft = Offset(palmCenter.x - r * 0.86f, palmCenter.y - r * 1.05f + 1.5f),
            size = Size(r * 1.72f, r * 2.05f),
            cornerRadius = CornerRadius(r * 0.85f, r * 0.85f),
        )
        drawRoundRect(
            color = skinTone,
            topLeft = Offset(palmCenter.x - r * 0.86f, palmCenter.y - r * 1.05f),
            size = Size(r * 1.72f, r * 2.05f),
            cornerRadius = CornerRadius(r * 0.85f, r * 0.85f),
        )
        // Sculpted angled thumb
        drawCircle(
            color = skinTone,
            radius = r * 0.44f,
            center = Offset(palmCenter.x + (thumbSide * r * 0.84f), palmCenter.y + r * 0.12f),
        )
    }
}

/** Darkens an RGB Color by multiplying its channels by [factor]. */
private fun shadeColor(color: Color, factor: Float): Color = Color(
    red = (color.red * factor).coerceIn(0f, 1f),
    green = (color.green * factor).coerceIn(0f, 1f),
    blue = (color.blue * factor).coerceIn(0f, 1f),
    alpha = color.alpha,
)

/** Lightens an RGB Color toward white by [amount]. */
private fun tintColor(color: Color, amount: Float): Color = Color(
    red = (color.red + (1f - color.red) * amount).coerceIn(0f, 1f),
    green = (color.green + (1f - color.green) * amount).coerceIn(0f, 1f),
    blue = (color.blue + (1f - color.blue) * amount).coerceIn(0f, 1f),
    alpha = color.alpha,
)
