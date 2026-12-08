package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.audio.SpokenWordPulse
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

enum class AvatarTrait {
    CAT_EARS,
    BUNNY,
    PANDA,
    FROG,
    DINO,
    BEAR,
    FOX,
    ROBOT,
    ALIEN_ANTENNA,
    CHICK_BEAK,
    NERD_GLASSES,
    STUDIO_BOB,
    POP_STAR,
    GAMER_HEADSET,
}

enum class AvatarBehavior(val label: String) {
    AUTO("Auto Hidup"),
    READ_COMMENTS("Baca Komen"),
    YAWN("Menguap"),
    NOD_AGREE("Mengangguk"),
    WAVE_HI("Sapa / Dadah"),
    THINKING("Mikir"),
    GIFT_EXCITED("Girang"),
}

data class AvatarGesturePulse(
    val behavior: AvatarBehavior = AvatarBehavior.AUTO,
    val sequence: Long = 0L,
)

enum class VirtualAvatarStyle(
    val displayName: String,
    val badge: String,
    val skinBase: Color,
    val skinShadow: Color,
    val hairColor: Color,
    val accentColor: Color,
    val jacketColor: Color,
    val lipColor: Color,
    val trait: AvatarTrait,
) {
    MOCHI(
        displayName = "Mochi",
        badge = "Kucing",
        skinBase = Color(0xFFFFDFD3),
        skinShadow = Color(0xFFF4BFA9),
        hairColor = Color(0xFFFF8FAB),
        accentColor = Color(0xFFFB7185),
        jacketColor = Color(0xFF3F1D38),
        lipColor = Color(0xFFE11D48),
        trait = AvatarTrait.CAT_EARS,
    ),
    LULU(
        displayName = "Lulu",
        badge = "Kelinci",
        skinBase = Color(0xFFFFF1F2),
        skinShadow = Color(0xFFFCE7F3),
        hairColor = Color(0xFFF472B6),
        accentColor = Color(0xFFEC4899),
        jacketColor = Color(0xFF500724),
        lipColor = Color(0xFFDB2777),
        trait = AvatarTrait.BUNNY,
    ),
    KERO(
        displayName = "Kero",
        badge = "Kodok",
        skinBase = Color(0xFF86EFAC),
        skinShadow = Color(0xFF4ADE80),
        hairColor = Color(0xFF16A34A),
        accentColor = Color(0xFFA3E635),
        jacketColor = Color(0xFF14532D),
        lipColor = Color(0xFF15803D),
        trait = AvatarTrait.FROG,
    ),
    BOBA(
        displayName = "Boba",
        badge = "Panda",
        skinBase = Color(0xFFFAFAFA),
        skinShadow = Color(0xFFE2E8F0),
        hairColor = Color(0xFF18181B),
        accentColor = Color(0xFF34D399),
        jacketColor = Color(0xFF064E3B),
        lipColor = Color(0xFFF43F5E),
        trait = AvatarTrait.PANDA,
    ),
    DINO(
        displayName = "Dino",
        badge = "Dino",
        skinBase = Color(0xFF5EEAD4),
        skinShadow = Color(0xFF2DD4BF),
        hairColor = Color(0xFFF59E0B),
        accentColor = Color(0xFFFBBF24),
        jacketColor = Color(0xFF134E4A),
        lipColor = Color(0xFF0F766E),
        trait = AvatarTrait.DINO,
    ),
    CICI(
        displayName = "Cici",
        badge = "Beruang",
        skinBase = Color(0xFFD99B66),
        skinShadow = Color(0xFFB47844),
        hairColor = Color(0xFF78350F),
        accentColor = Color(0xFFF59E0B),
        jacketColor = Color(0xFF451A03),
        lipColor = Color(0xFF9A3412),
        trait = AvatarTrait.BEAR,
    ),
    MIMI(
        displayName = "Mimi",
        badge = "Rubah",
        skinBase = Color(0xFFFB923C),
        skinShadow = Color(0xFFEA580C),
        hairColor = Color(0xFFFFF7ED),
        accentColor = Color(0xFFFDBA74),
        jacketColor = Color(0xFF431407),
        lipColor = Color(0xFFC2410C),
        trait = AvatarTrait.FOX,
    ),
    ROBO(
        displayName = "Robo",
        badge = "Robot",
        skinBase = Color(0xFFCBD5E1),
        skinShadow = Color(0xFF94A3B8),
        hairColor = Color(0xFF334155),
        accentColor = Color(0xFF22D3EE),
        jacketColor = Color(0xFF0F172A),
        lipColor = Color(0xFF22D3EE),
        trait = AvatarTrait.ROBOT,
    ),
    PIKO(
        displayName = "Piko",
        badge = "Alien",
        skinBase = Color(0xFFA7F3D0),
        skinShadow = Color(0xFF6EE7B7),
        hairColor = Color(0xFF059669),
        accentColor = Color(0xFFFACC15),
        jacketColor = Color(0xFF1E1B4B),
        lipColor = Color(0xFF047857),
        trait = AvatarTrait.ALIEN_ANTENNA,
    ),
    KOKO(
        displayName = "Koko",
        badge = "Bebek",
        skinBase = Color(0xFFFDE047),
        skinShadow = Color(0xFFFACC15),
        hairColor = Color(0xFFFEF08A),
        accentColor = Color(0xFFFB923C),
        jacketColor = Color(0xFF1D4ED8),
        lipColor = Color(0xFFF97316),
        trait = AvatarTrait.CHICK_BEAK,
    ),
    MILO(
        displayName = "Milo",
        badge = "Kocak",
        skinBase = Color(0xFFF6CBB3),
        skinShadow = Color(0xFFE2A88A),
        hairColor = Color(0xFF78350F),
        accentColor = Color(0xFF38BDF8),
        jacketColor = Color(0xFF312E81),
        lipColor = Color(0xFFD97757),
        trait = AvatarTrait.NERD_GLASSES,
    ),
    NOVA(
        displayName = "Nova",
        badge = "Cyber",
        skinBase = Color(0xFFF6CBB3),
        skinShadow = Color(0xFFE3AE92),
        hairColor = Color(0xFF1D2440),
        accentColor = Color(0xFF22D3EE),
        jacketColor = Color(0xFF1E293B),
        lipColor = Color(0xFFD96B78),
        trait = AvatarTrait.STUDIO_BOB,
    ),
    SORA(
        displayName = "Sora",
        badge = "Idol",
        skinBase = Color(0xFFF2C2A8),
        skinShadow = Color(0xFFDC9F82),
        hairColor = Color(0xFF5B21B6),
        accentColor = Color(0xFFC084FC),
        jacketColor = Color(0xFF3B0764),
        lipColor = Color(0xFFE05D76),
        trait = AvatarTrait.POP_STAR,
    ),
    RAKA(
        displayName = "Raka",
        badge = "Gamer",
        skinBase = Color(0xFFE8B496),
        skinShadow = Color(0xFFCF9676),
        hairColor = Color(0xFF141824),
        accentColor = Color(0xFF10B981),
        jacketColor = Color(0xFF0F172A),
        lipColor = Color(0xFFC2746E),
        trait = AvatarTrait.GAMER_HEADSET,
    ),
}

private data class VisemeShape(
    val open: Float,
    val width: Float,
)

private fun charToViseme(ch: Char): VisemeShape {
    return when (ch.lowercaseChar()) {
        'a' -> VisemeShape(open = 0.96f, width = 1.06f)
        'e' -> VisemeShape(open = 0.64f, width = 1.14f)
        'i' -> VisemeShape(open = 0.44f, width = 1.18f)
        'o' -> VisemeShape(open = 0.84f, width = 0.68f)
        'u' -> VisemeShape(open = 0.58f, width = 0.60f)
        'm', 'b', 'p' -> VisemeShape(open = 0.04f, width = 0.92f)
        'f', 'v' -> VisemeShape(open = 0.22f, width = 0.96f)
        else -> VisemeShape(open = 0.38f, width = 0.96f)
    }
}

@Composable
fun AnimatedVirtualHostCanvas(
    style: VirtualAvatarStyle,
    isSpeaking: Boolean,
    wordPulse: SpokenWordPulse,
    selectedBehavior: AvatarBehavior = AvatarBehavior.AUTO,
    gesturePulse: AvatarGesturePulse = AvatarGesturePulse(),
    onAutoBehaviorChanged: ((AvatarBehavior) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var targetOpen by remember { mutableFloatStateOf(0.05f) }
    var targetWidth by remember { mutableFloatStateOf(0.95f) }
    var isBlinking by remember { mutableStateOf(false) }

    // Effective behavior when AUTO is enabled (cycles natural host habits & live reactions)
    var autoBehavior by remember { mutableStateOf(AvatarBehavior.READ_COMMENTS) }
    var temporaryOverride by remember { mutableStateOf<AvatarBehavior?>(null) }

    // Event-triggered pulse (e.g. new comment -> READ_COMMENTS, gift -> GIFT_EXCITED, manual tap)
    LaunchedEffect(gesturePulse.sequence) {
        if (gesturePulse.sequence > 0L && gesturePulse.behavior != AvatarBehavior.AUTO) {
            temporaryOverride = gesturePulse.behavior
            val durationMs = when (gesturePulse.behavior) {
                AvatarBehavior.YAWN -> 2900L
                AvatarBehavior.GIFT_EXCITED -> 2800L
                AvatarBehavior.WAVE_HI -> 2400L
                else -> 2200L
            }
            delay(durationMs)
            temporaryOverride = null
        }
    }

    // Natural idle life cycle (glancing at comments, yawning occasionally, nodding, thinking)
    LaunchedEffect(selectedBehavior, isSpeaking) {
        if (selectedBehavior != AvatarBehavior.AUTO) {
            autoBehavior = selectedBehavior
            onAutoBehaviorChanged?.invoke(selectedBehavior)
            return@LaunchedEffect
        }
        val script = listOf(
            AvatarBehavior.READ_COMMENTS to 3400L,
            AvatarBehavior.NOD_AGREE to 1800L,
            AvatarBehavior.AUTO to 3000L,
            AvatarBehavior.READ_COMMENTS to 3600L,
            AvatarBehavior.THINKING to 2200L,
            AvatarBehavior.AUTO to 3200L,
            AvatarBehavior.YAWN to 2800L,
            AvatarBehavior.WAVE_HI to 2100L,
        )
        var step = 0
        while (true) {
            val (behavior, duration) = script[step % script.size]
            autoBehavior = if (isSpeaking && behavior == AvatarBehavior.YAWN) {
                AvatarBehavior.READ_COMMENTS
            } else {
                behavior
            }
            onAutoBehaviorChanged?.invoke(autoBehavior)
            delay(duration)
            step++
        }
    }

    val effectiveBehavior = when {
        selectedBehavior != AvatarBehavior.AUTO -> selectedBehavior
        temporaryOverride != null -> temporaryOverride!!
        else -> autoBehavior
    }

    LaunchedEffect(effectiveBehavior) {
        onAutoBehaviorChanged?.invoke(effectiveBehavior)
    }

    // Natural eye blink loop
    LaunchedEffect(Unit) {
        while (true) {
            delay(2800L)
            isBlinking = true
            delay(130L)
            isBlinking = false
        }
    }

    // Lip-sync mouth target (driven by real vocal RMS amplitude + vowel visemes when speaking)
    LaunchedEffect(wordPulse.sequence, isSpeaking, effectiveBehavior) {
        if (isSpeaking) {
            if (wordPulse.amplitude > 0.001f) {
                val word = wordPulse.word
                val vowelHint = word.firstOrNull {
                    it.lowercaseChar() in listOf('a', 'e', 'i', 'o', 'u', 'm', 'b', 'p')
                }?.let { charToViseme(it) }
                val amp = wordPulse.amplitude.coerceIn(0f, 1f)
                targetOpen = (amp * 0.98f).coerceIn(0.05f, 0.98f)
                targetWidth = if (vowelHint != null) {
                    (0.70f * vowelHint.width + 0.30f * (0.9f + amp * 0.2f)).coerceIn(0.60f, 1.20f)
                } else {
                    (0.84f + amp * 0.28f).coerceIn(0.70f, 1.18f)
                }
            } else {
                val word = wordPulse.word
                if (word.isNotEmpty()) {
                    val vowelsAndStops = word.filter {
                        it.lowercaseChar() in listOf('a', 'e', 'i', 'o', 'u', 'm', 'b', 'p')
                    }.ifEmpty { word }
                    val stepDelay = (220L / vowelsAndStops.length.coerceAtLeast(1)).coerceIn(55L, 120L)
                    for (ch in vowelsAndStops) {
                        if (!isSpeaking) break
                        val v = charToViseme(ch)
                        targetOpen = v.open
                        targetWidth = v.width
                        delay(stepDelay)
                    }
                    if (isSpeaking) {
                        targetOpen = 0.14f
                        targetWidth = 0.94f
                    }
                } else {
                    while (isSpeaking) {
                        targetOpen = 0.82f
                        targetWidth = 1.02f
                        delay(115L)
                        targetOpen = 0.18f
                        targetWidth = 0.85f
                        delay(95L)
                    }
                }
            }
        } else {
            when (effectiveBehavior) {
                AvatarBehavior.YAWN -> {
                    targetOpen = 0.25f
                    targetWidth = 0.72f
                    delay(220L)
                    targetOpen = 0.96f
                    targetWidth = 0.62f
                    delay(1500L)
                    targetOpen = 0.35f
                    targetWidth = 0.78f
                    delay(450L)
                    targetOpen = 0.04f
                    targetWidth = 0.96f
                }
                AvatarBehavior.GIFT_EXCITED -> {
                    targetOpen = 0.62f
                    targetWidth = 1.16f
                }
                AvatarBehavior.WAVE_HI -> {
                    targetOpen = 0.42f
                    targetWidth = 1.12f
                }
                AvatarBehavior.THINKING -> {
                    targetOpen = 0.05f
                    targetWidth = 0.64f
                }
                else -> {
                    targetOpen = 0.04f
                    targetWidth = 0.96f
                }
            }
        }
    }

    val mouthOpen by animateFloatAsState(
        targetValue = targetOpen,
        animationSpec = spring(
            dampingRatio = if (effectiveBehavior == AvatarBehavior.YAWN && !isSpeaking) 0.85f else 0.70f,
            stiffness = if (effectiveBehavior == AvatarBehavior.YAWN && !isSpeaking) 190f else 720f,
        ),
        label = "mouth_open",
    )
    val mouthWidth by animateFloatAsState(
        targetValue = targetWidth,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = 560f),
        label = "mouth_width",
    )

    val isSleepyYawn = effectiveBehavior == AvatarBehavior.YAWN && !isSpeaking
    val isHappySquint = effectiveBehavior == AvatarBehavior.NOD_AGREE || effectiveBehavior == AvatarBehavior.GIFT_EXCITED

    val eyeScaleY by animateFloatAsState(
        targetValue = when {
            isBlinking -> 0.08f
            isSleepyYawn -> 0.16f
            else -> 1f
        },
        animationSpec = tween(durationMillis = if (isSleepyYawn) 260 else 90),
        label = "eye_blink",
    )

    // Gaze targets for reading comments, thinking, etc.
    val idleTransition = rememberInfiniteTransition(label = "host_idle")
    val chatScanPhase by idleTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "chat_scan",
    )
    val breathOffset by idleTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isSpeaking) 950 else 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breath",
    )
    val headTilt by idleTransition.animateFloat(
        initialValue = -2.6f,
        targetValue = 2.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isSpeaking) 750 else 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "head_tilt",
    )
    val nodCycle by idleTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "nod_cycle",
    )
    val waveCycle by idleTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(280, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "wave_cycle",
    )

    val gazeX by animateFloatAsState(
        targetValue = when (effectiveBehavior) {
            AvatarBehavior.READ_COMMENTS -> chatScanPhase * 0.55f + 0.15f
            AvatarBehavior.THINKING -> 0.48f
            AvatarBehavior.YAWN -> 0f
            else -> if (isSpeaking) chatScanPhase * 0.16f else 0f
        },
        animationSpec = tween(240),
        label = "gaze_x",
    )
    val gazeY by animateFloatAsState(
        targetValue = when (effectiveBehavior) {
            AvatarBehavior.READ_COMMENTS -> 0.52f
            AvatarBehavior.THINKING -> -0.45f
            AvatarBehavior.YAWN -> -0.15f
            else -> 0f
        },
        animationSpec = tween(260),
        label = "gaze_y",
    )
    val handRaiseProgress by animateFloatAsState(
        targetValue = when (effectiveBehavior) {
            AvatarBehavior.YAWN -> if (isSpeaking) 0f else 1f
            AvatarBehavior.WAVE_HI -> 1f
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 280f),
        label = "hand_raise",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val minDim = minOf(w, h)
        val cx = w / 2f

        val extraNodY = when (effectiveBehavior) {
            AvatarBehavior.NOD_AGREE -> nodCycle * minDim * 0.026f
            AvatarBehavior.READ_COMMENTS -> (nodCycle - 0.5f) * minDim * 0.014f + minDim * 0.012f
            AvatarBehavior.GIFT_EXCITED -> nodCycle * -minDim * 0.022f
            AvatarBehavior.YAWN -> -minDim * 0.018f * handRaiseProgress
            else -> 0f
        }
        val cy = h * 0.47f + breathOffset * (minDim * if (isSpeaking) 0.015f else 0.008f) + extraNodY

        // Studio backdrop
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    style.accentColor.copy(alpha = if (isSpeaking || effectiveBehavior == AvatarBehavior.GIFT_EXCITED) 0.30f else 0.14f),
                    Color(0xFF0B1120),
                    Color(0xFF060912),
                ),
                center = Offset(cx, cy),
                radius = minDim * 0.85f,
            ),
        )

        // Studio halo ring
        drawCircle(
            color = style.accentColor.copy(alpha = if (isSpeaking || effectiveBehavior == AvatarBehavior.GIFT_EXCITED) 0.48f else 0.18f),
            radius = minDim * 0.37f,
            center = Offset(cx, cy),
            style = Stroke(width = minDim * 0.012f),
        )

        // Shoulders & Jacket
        val shoulderTop = cy + minDim * 0.24f - extraNodY * 0.5f
        val shoulderPath = Path().apply {
            moveTo(cx - minDim * 0.42f, h)
            cubicTo(
                cx - minDim * 0.38f, shoulderTop,
                cx - minDim * 0.16f, shoulderTop - minDim * 0.02f,
                cx, shoulderTop,
            )
            cubicTo(
                cx + minDim * 0.16f, shoulderTop - minDim * 0.02f,
                cx + minDim * 0.38f, shoulderTop,
                cx + minDim * 0.42f, h,
            )
            close()
        }
        drawPath(path = shoulderPath, color = style.jacketColor)

        // Collar trim / Robot core
        if (style.trait == AvatarTrait.ROBOT) {
            drawCircle(
                color = style.accentColor.copy(alpha = if (isSpeaking) 0.9f else 0.4f),
                radius = minDim * 0.042f,
                center = Offset(cx, shoulderTop + minDim * 0.11f),
            )
        } else {
            drawLine(
                color = style.accentColor.copy(alpha = 0.85f),
                start = Offset(cx - minDim * 0.09f, shoulderTop + minDim * 0.02f),
                end = Offset(cx, shoulderTop + minDim * 0.18f),
                strokeWidth = minDim * 0.012f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = style.accentColor.copy(alpha = 0.85f),
                start = Offset(cx + minDim * 0.09f, shoulderTop + minDim * 0.02f),
                end = Offset(cx, shoulderTop + minDim * 0.18f),
                strokeWidth = minDim * 0.012f,
                cap = StrokeCap.Round,
            )
        }

        // Neck
        val neckW = minDim * 0.11f
        val neckH = minDim * 0.14f
        drawRoundRect(
            color = style.skinShadow,
            topLeft = Offset(cx - neckW / 2f, cy + minDim * 0.14f),
            size = Size(neckW, neckH),
            cornerRadius = CornerRadius(neckW / 3f, neckW / 3f),
        )

        val headTiltAngle = when (effectiveBehavior) {
            AvatarBehavior.THINKING -> 8.5f + headTilt * 0.3f
            AvatarBehavior.READ_COMMENTS -> -5.5f + chatScanPhase * 2.5f
            AvatarBehavior.YAWN -> -6.5f * handRaiseProgress
            AvatarBehavior.GIFT_EXCITED -> headTilt * 1.4f
            AvatarBehavior.WAVE_HI -> -4.0f + waveCycle * 1.8f
            else -> if (isSpeaking) headTilt else headTilt * 0.45f
        }

        val mouthY = cy + minDim * 0.10f
        var headRxPublic = minDim * 0.21f
        var headRyPublic = minDim * 0.21f

        rotate(degrees = headTiltAngle, pivot = Offset(cx, cy)) {
            val isCartoon = style.trait in listOf(
                AvatarTrait.CAT_EARS,
                AvatarTrait.BUNNY,
                AvatarTrait.PANDA,
                AvatarTrait.FROG,
                AvatarTrait.DINO,
                AvatarTrait.BEAR,
                AvatarTrait.FOX,
                AvatarTrait.ROBOT,
                AvatarTrait.ALIEN_ANTENNA,
                AvatarTrait.CHICK_BEAK,
            )
            val headRx = minDim * if (isCartoon) 0.215f else 0.19f
            val headRy = minDim * if (isCartoon) 0.210f else 0.23f
            headRxPublic = headRx
            headRyPublic = headRy

            // Back hair for female/idol styles
            if (style.trait in listOf(AvatarTrait.STUDIO_BOB, AvatarTrait.POP_STAR, AvatarTrait.CAT_EARS)) {
                drawOval(
                    color = style.hairColor,
                    topLeft = Offset(cx - headRx * 1.22f, cy - headRy * 1.12f),
                    size = Size(headRx * 2.44f, headRy * 2.25f),
                )
            }

            // Trait-specific back/top ears, horns, spikes, or antennas
            when (style.trait) {
                AvatarTrait.CAT_EARS, AvatarTrait.FOX -> {
                    val earScale = if (style.trait == AvatarTrait.FOX) 1.48f else 1.38f
                    val leftEar = Path().apply {
                        moveTo(cx - headRx * 0.88f, cy - headRy * 0.45f)
                        lineTo(cx - headRx * 0.98f, cy - headRy * earScale)
                        lineTo(cx - headRx * 0.26f, cy - headRy * 0.88f)
                        close()
                    }
                    val rightEar = Path().apply {
                        moveTo(cx + headRx * 0.88f, cy - headRy * 0.45f)
                        lineTo(cx + headRx * 0.98f, cy - headRy * earScale)
                        lineTo(cx + headRx * 0.26f, cy - headRy * 0.88f)
                        close()
                    }
                    val outerCol = if (style.trait == AvatarTrait.FOX) style.skinBase else style.hairColor
                    val innerCol = if (style.trait == AvatarTrait.FOX) style.hairColor else style.accentColor.copy(alpha = 0.72f)
                    drawPath(leftEar, color = outerCol)
                    drawPath(rightEar, color = outerCol)

                    val leftInner = Path().apply {
                        moveTo(cx - headRx * 0.80f, cy - headRy * 0.56f)
                        lineTo(cx - headRx * 0.88f, cy - headRy * (earScale - 0.18f))
                        lineTo(cx - headRx * 0.40f, cy - headRy * 0.84f)
                        close()
                    }
                    val rightInner = Path().apply {
                        moveTo(cx + headRx * 0.80f, cy - headRy * 0.56f)
                        lineTo(cx + headRx * 0.88f, cy - headRy * (earScale - 0.18f))
                        lineTo(cx + headRx * 0.40f, cy - headRy * 0.84f)
                        close()
                    }
                    drawPath(leftInner, color = innerCol)
                    drawPath(rightInner, color = innerCol)
                }

                AvatarTrait.BUNNY -> {
                    listOf(-1f, 1f).forEach { dir ->
                        val earCx = cx + dir * headRx * 0.46f
                        val earTop = cy - headRy * 1.72f + breathOffset * minDim * 0.01f
                        val earW = headRx * 0.44f
                        val earH = headRy * 1.05f
                        drawOval(
                            color = style.skinBase,
                            topLeft = Offset(earCx - earW / 2f, earTop),
                            size = Size(earW, earH),
                        )
                        drawOval(
                            color = style.hairColor.copy(alpha = 0.75f),
                            topLeft = Offset(earCx - earW * 0.28f, earTop + earH * 0.14f),
                            size = Size(earW * 0.56f, earH * 0.72f),
                        )
                    }
                }

                AvatarTrait.PANDA, AvatarTrait.BEAR -> {
                    val earR = minDim * 0.082f
                    val earOuter = if (style.trait == AvatarTrait.BEAR) style.skinShadow else style.hairColor
                    drawCircle(
                        color = earOuter,
                        radius = earR,
                        center = Offset(cx - headRx * 0.78f, cy - headRy * 0.78f),
                    )
                    drawCircle(
                        color = earOuter,
                        radius = earR,
                        center = Offset(cx + headRx * 0.78f, cy - headRy * 0.78f),
                    )
                    if (style.trait == AvatarTrait.BEAR) {
                        drawCircle(
                            color = Color(0xFFFDE68A),
                            radius = earR * 0.55f,
                            center = Offset(cx - headRx * 0.78f, cy - headRy * 0.78f),
                        )
                        drawCircle(
                            color = Color(0xFFFDE68A),
                            radius = earR * 0.55f,
                            center = Offset(cx + headRx * 0.78f, cy - headRy * 0.78f),
                        )
                    }
                }

                AvatarTrait.DINO -> {
                    listOf(-0.34f, 0f, 0.34f).forEachIndexed { idx, xOff ->
                        val spikeH = if (idx == 1) 1.36f else 1.24f
                        val spike = Path().apply {
                            moveTo(cx + headRx * (xOff - 0.16f), cy - headRy * 0.84f)
                            lineTo(cx + headRx * xOff, cy - headRy * spikeH)
                            lineTo(cx + headRx * (xOff + 0.16f), cy - headRy * 0.84f)
                            close()
                        }
                        drawPath(spike, color = style.hairColor)
                    }
                }

                AvatarTrait.FROG -> {
                    val domeR = minDim * 0.088f
                    listOf(-0.48f, 0.48f).forEach { xOff ->
                        drawCircle(
                            color = style.skinBase,
                            radius = domeR,
                            center = Offset(cx + headRx * xOff, cy - headRy * 0.78f),
                        )
                    }
                }

                AvatarTrait.ROBOT -> {
                    drawRoundRect(
                        color = style.accentColor,
                        topLeft = Offset(cx - headRx * 1.15f, cy - minDim * 0.04f),
                        size = Size(headRx * 2.3f, minDim * 0.09f),
                        cornerRadius = CornerRadius(minDim * 0.03f, minDim * 0.03f),
                    )
                    val tip = Offset(cx, cy - headRy * 1.36f)
                    drawLine(
                        color = style.hairColor,
                        start = Offset(cx, cy - headRy * 0.92f),
                        end = tip,
                        strokeWidth = minDim * 0.015f,
                        cap = StrokeCap.Round,
                    )
                    drawCircle(
                        color = if (isSpeaking || effectiveBehavior == AvatarBehavior.GIFT_EXCITED) style.accentColor else Color(0xFFFACC15),
                        radius = minDim * 0.028f,
                        center = tip,
                    )
                }

                AvatarTrait.ALIEN_ANTENNA -> {
                    listOf(-1f, 1f).forEach { dir ->
                        val base = Offset(cx + dir * headRx * 0.42f, cy - headRy * 0.88f)
                        val tip = Offset(cx + dir * headRx * 0.65f, cy - headRy * 1.38f + breathOffset * minDim * 0.014f)
                        drawLine(
                            color = style.hairColor,
                            start = base,
                            end = tip,
                            strokeWidth = minDim * 0.015f,
                            cap = StrokeCap.Round,
                        )
                        drawCircle(
                            color = style.accentColor,
                            radius = minDim * 0.032f,
                            center = tip,
                        )
                    }
                }

                AvatarTrait.CHICK_BEAK -> {
                    val tuft = Path().apply {
                        moveTo(cx - minDim * 0.025f, cy - headRy * 0.92f)
                        quadraticTo(cx - minDim * 0.06f, cy - headRy * 1.32f, cx + minDim * 0.02f, cy - headRy * 1.18f)
                        quadraticTo(cx + minDim * 0.08f, cy - headRy * 1.35f, cx + minDim * 0.04f, cy - headRy * 0.92f)
                        close()
                    }
                    drawPath(tuft, color = style.accentColor)
                }

                else -> {
                    val earR = minDim * 0.036f
                    drawCircle(color = style.skinShadow, radius = earR, center = Offset(cx - headRx * 0.98f, cy + minDim * 0.02f))
                    drawCircle(color = style.skinShadow, radius = earR, center = Offset(cx + headRx * 0.98f, cy + minDim * 0.02f))
                }
            }

            // Head shape
            if (style.trait == AvatarTrait.ROBOT) {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(style.skinBase, style.skinShadow),
                        startY = cy - headRy,
                        endY = cy + headRy,
                    ),
                    topLeft = Offset(cx - headRx, cy - headRy * 0.94f),
                    size = Size(headRx * 2f, headRy * 1.88f),
                    cornerRadius = CornerRadius(minDim * 0.085f, minDim * 0.085f),
                )
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(cx - headRx * 0.80f, cy - headRy * 0.56f),
                    size = Size(headRx * 1.60f, headRy * 0.72f),
                    cornerRadius = CornerRadius(minDim * 0.045f, minDim * 0.045f),
                )
            } else {
                drawOval(
                    brush = Brush.verticalGradient(
                        colors = listOf(style.skinBase, style.skinShadow),
                        startY = cy - headRy,
                        endY = cy + headRy,
                    ),
                    topLeft = Offset(cx - headRx, cy - headRy),
                    size = Size(headRx * 2f, headRy * 2f),
                )
            }

            if (style.trait == AvatarTrait.FOX) {
                drawOval(
                    color = style.hairColor,
                    topLeft = Offset(cx - headRx * 0.95f, cy + headRy * 0.06f),
                    size = Size(headRx * 1.9f, headRy * 0.88f),
                )
            }

            if (style.trait == AvatarTrait.BEAR) {
                drawOval(
                    color = Color(0xFFFEF3C7),
                    topLeft = Offset(cx - headRx * 0.44f, cy + headRy * 0.14f),
                    size = Size(headRx * 0.88f, headRy * 0.68f),
                )
            }

            if (style.trait in listOf(
                    AvatarTrait.STUDIO_BOB,
                    AvatarTrait.POP_STAR,
                    AvatarTrait.GAMER_HEADSET,
                    AvatarTrait.NERD_GLASSES,
                    AvatarTrait.CAT_EARS,
                )
            ) {
                val hairPath = Path().apply {
                    moveTo(cx - headRx * 1.04f, cy - headRy * 0.22f)
                    cubicTo(
                        cx - headRx * 1.08f, cy - headRy * 1.18f,
                        cx + headRx * 1.08f, cy - headRy * 1.18f,
                        cx + headRx * 1.04f, cy - headRy * 0.22f,
                    )
                    cubicTo(
                        cx + headRx * 0.55f, cy - headRy * 0.65f,
                        cx - headRx * 0.25f, cy - headRy * 0.45f,
                        cx - headRx * 1.04f, cy - headRy * 0.22f,
                    )
                    close()
                }
                drawPath(path = hairPath, color = style.hairColor)
            }

            if (style.trait == AvatarTrait.POP_STAR) {
                drawCircle(
                    color = Color(0xFFFACC15),
                    radius = minDim * 0.022f,
                    center = Offset(cx + headRx * 0.58f, cy - headRy * 0.46f),
                )
            }

            val eyeOffsetX = if (style.trait == AvatarTrait.FROG) headRx * 0.48f else headRx * 0.42f
            val eyeY = if (style.trait == AvatarTrait.FROG) cy - headRy * 0.78f else cy - headRy * 0.10f

            if (style.trait == AvatarTrait.PANDA) {
                listOf(-eyeOffsetX, eyeOffsetX).forEach { dx ->
                    drawOval(
                        color = style.hairColor,
                        topLeft = Offset(cx + dx - minDim * 0.068f, eyeY - minDim * 0.052f),
                        size = Size(minDim * 0.136f, minDim * 0.104f),
                    )
                }
            }

            // Dynamic Eyebrows (raised on thinking/excited, slightly lowered when reading comments)
            val leftBrowLift = when {
                isSpeaking -> mouthOpen * minDim * 0.016f
                effectiveBehavior == AvatarBehavior.THINKING -> minDim * 0.022f
                effectiveBehavior == AvatarBehavior.GIFT_EXCITED -> minDim * 0.022f
                effectiveBehavior == AvatarBehavior.READ_COMMENTS -> -minDim * 0.008f
                else -> 0f
            }
            val rightBrowLift = when {
                isSpeaking -> mouthOpen * minDim * 0.016f
                effectiveBehavior == AvatarBehavior.THINKING -> -minDim * 0.006f
                effectiveBehavior == AvatarBehavior.GIFT_EXCITED -> minDim * 0.022f
                effectiveBehavior == AvatarBehavior.READ_COMMENTS -> -minDim * 0.008f
                else -> 0f
            }
            if (style.trait !in listOf(AvatarTrait.PANDA, AvatarTrait.FROG, AvatarTrait.ROBOT)) {
                val browColor = if (style.trait == AvatarTrait.FOX) Color(0xFF7C2D12) else style.hairColor
                val leftBrowY = eyeY - minDim * 0.056f - leftBrowLift
                val rightBrowY = eyeY - minDim * 0.056f - rightBrowLift
                drawLine(
                    color = browColor,
                    start = Offset(cx - eyeOffsetX - minDim * 0.042f, leftBrowY),
                    end = Offset(cx - eyeOffsetX + minDim * 0.042f, leftBrowY - minDim * 0.008f),
                    strokeWidth = minDim * 0.013f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = browColor,
                    start = Offset(cx + eyeOffsetX - minDim * 0.042f, rightBrowY - minDim * 0.008f),
                    end = Offset(cx + eyeOffsetX + minDim * 0.042f, rightBrowY),
                    strokeWidth = minDim * 0.013f,
                    cap = StrokeCap.Round,
                )
            }

            // Eyes (supports blinking, happy ^ ^ arcs, sleepy yawn lines, and directional gaze for reading comments/thinking)
            if (style.trait == AvatarTrait.ROBOT) {
                listOf(-eyeOffsetX, eyeOffsetX).forEach { dx ->
                    val ex = cx + dx + gazeX * minDim * 0.016f
                    val ey = eyeY + gazeY * minDim * 0.012f
                    when {
                        isBlinking || isSleepyYawn -> {
                            drawLine(
                                color = style.accentColor,
                                start = Offset(ex - minDim * 0.034f, eyeY),
                                end = Offset(ex + minDim * 0.034f, eyeY),
                                strokeWidth = minDim * 0.014f,
                                cap = StrokeCap.Round,
                            )
                        }
                        isHappySquint -> {
                            val arc = Path().apply {
                                moveTo(ex - minDim * 0.035f, eyeY + minDim * 0.01f)
                                quadraticTo(ex, eyeY - minDim * 0.035f, ex + minDim * 0.035f, eyeY + minDim * 0.01f)
                            }
                            drawPath(arc, color = style.accentColor, style = Stroke(width = minDim * 0.015f, cap = StrokeCap.Round))
                        }
                        else -> {
                            drawCircle(color = style.accentColor, radius = minDim * 0.036f, center = Offset(ex, ey))
                            drawCircle(color = Color.White, radius = minDim * 0.014f, center = Offset(ex - minDim * 0.01f, ey - minDim * 0.01f))
                        }
                    }
                }
            } else {
                val eyeScaleFactor = if (isCartoon) 1.18f else 1.0f
                val eyeW = minDim * 0.074f * eyeScaleFactor
                val eyeH = (minDim * 0.056f * eyeScaleFactor * eyeScaleY).coerceAtLeast(minDim * 0.006f)
                listOf(-eyeOffsetX, eyeOffsetX).forEach { dx ->
                    val ex = cx + dx
                    if (isHappySquint && !isSpeaking) {
                        val happyEye = Path().apply {
                            moveTo(ex - eyeW * 0.42f, eyeY + minDim * 0.008f)
                            quadraticTo(ex, eyeY - minDim * 0.036f, ex + eyeW * 0.42f, eyeY + minDim * 0.008f)
                        }
                        drawPath(
                            path = happyEye,
                            color = Color(0xFF1E293B),
                            style = Stroke(width = minDim * 0.014f, cap = StrokeCap.Round),
                        )
                    } else {
                        drawOval(
                            color = Color.White,
                            topLeft = Offset(ex - eyeW / 2f, eyeY - eyeH / 2f),
                            size = Size(eyeW, eyeH),
                        )
                        if (!isBlinking && !isSleepyYawn) {
                            val irisR = minDim * 0.023f * eyeScaleFactor
                            val pupilShiftX = gazeX * (eyeW * 0.24f)
                            val pupilShiftY = gazeY * (eyeH * 0.22f)
                            val px = ex + pupilShiftX
                            val py = eyeY + pupilShiftY
                            drawCircle(color = Color(0xFF1E293B), radius = irisR, center = Offset(px, py))
                            drawCircle(color = style.accentColor.copy(alpha = 0.6f), radius = irisR * 0.68f, center = Offset(px, py))
                            drawCircle(color = Color.Black, radius = irisR * 0.42f, center = Offset(px, py))
                            drawCircle(
                                color = Color.White,
                                radius = irisR * 0.30f,
                                center = Offset(px - irisR * 0.34f, py - irisR * 0.34f),
                            )
                        } else if (isSleepyYawn) {
                            // Droopy sleepy curved lash line
                            val sleepyArc = Path().apply {
                                moveTo(ex - eyeW * 0.44f, eyeY)
                                quadraticTo(ex, eyeY + minDim * 0.024f, ex + eyeW * 0.44f, eyeY)
                            }
                            drawPath(
                                path = sleepyArc,
                                color = Color(0xFF1E293B),
                                style = Stroke(width = minDim * 0.012f, cap = StrokeCap.Round),
                            )
                        }
                    }
                }
            }

            if (style.trait == AvatarTrait.NERD_GLASSES) {
                val frameR = minDim * 0.070f
                drawCircle(
                    color = Color(0xFF0F172A),
                    radius = frameR,
                    center = Offset(cx - eyeOffsetX, eyeY),
                    style = Stroke(width = minDim * 0.012f),
                )
                drawCircle(
                    color = Color(0xFF0F172A),
                    radius = frameR,
                    center = Offset(cx + eyeOffsetX, eyeY),
                    style = Stroke(width = minDim * 0.012f),
                )
                drawLine(
                    color = Color(0xFF0F172A),
                    start = Offset(cx - eyeOffsetX + frameR, eyeY),
                    end = Offset(cx + eyeOffsetX - frameR, eyeY),
                    strokeWidth = minDim * 0.012f,
                )
            }

            // Cute Nose & Whiskers
            when (style.trait) {
                AvatarTrait.CAT_EARS, AvatarTrait.PANDA, AvatarTrait.BUNNY, AvatarTrait.BEAR, AvatarTrait.FOX -> {
                    val noseColor = when (style.trait) {
                        AvatarTrait.PANDA, AvatarTrait.BEAR, AvatarTrait.FOX -> Color(0xFF1E293B)
                        else -> style.lipColor
                    }
                    drawOval(
                        color = noseColor,
                        topLeft = Offset(cx - minDim * 0.020f, cy + headRy * 0.14f),
                        size = Size(minDim * 0.040f, minDim * 0.026f),
                    )
                    if (style.trait == AvatarTrait.CAT_EARS || style.trait == AvatarTrait.BUNNY) {
                        listOf(-1f, 1f).forEach { dir ->
                            drawLine(
                                color = Color(0xFF94A3B8).copy(alpha = 0.7f),
                                start = Offset(cx + dir * headRx * 0.56f, cy + headRy * 0.22f),
                                end = Offset(cx + dir * headRx * 0.92f, cy + headRy * 0.14f),
                                strokeWidth = minDim * 0.006f,
                                cap = StrokeCap.Round,
                            )
                            drawLine(
                                color = Color(0xFF94A3B8).copy(alpha = 0.7f),
                                start = Offset(cx + dir * headRx * 0.56f, cy + headRy * 0.30f),
                                end = Offset(cx + dir * headRx * 0.92f, cy + headRy * 0.32f),
                                strokeWidth = minDim * 0.006f,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
                AvatarTrait.FROG, AvatarTrait.DINO -> {
                    listOf(-0.022f, 0.022f).forEach { dx ->
                        drawCircle(
                            color = style.lipColor,
                            radius = minDim * 0.007f,
                            center = Offset(cx + minDim * dx, cy + headRy * 0.08f),
                        )
                    }
                }
                AvatarTrait.CHICK_BEAK, AvatarTrait.ROBOT -> Unit
                else -> {
                    drawLine(
                        color = style.skinShadow.copy(alpha = 0.85f),
                        start = Offset(cx, cy + headRy * 0.02f),
                        end = Offset(cx - minDim * 0.012f, cy + headRy * 0.22f),
                        strokeWidth = minDim * 0.010f,
                        cap = StrokeCap.Round,
                    )
                }
            }

            if (style.trait != AvatarTrait.ROBOT) {
                val blushAlpha = if (effectiveBehavior == AvatarBehavior.GIFT_EXCITED) 0.42f else 0.24f
                drawOval(
                    color = style.lipColor.copy(alpha = blushAlpha),
                    topLeft = Offset(cx - headRx * 0.74f, cy + headRy * 0.16f),
                    size = Size(minDim * 0.074f, minDim * 0.038f),
                )
                drawOval(
                    color = style.lipColor.copy(alpha = blushAlpha),
                    topLeft = Offset(cx + headRx * 0.74f - minDim * 0.074f, cy + headRy * 0.16f),
                    size = Size(minDim * 0.074f, minDim * 0.038f),
                )
            }

            if (style.trait == AvatarTrait.GAMER_HEADSET) {
                drawOval(
                    color = style.hairColor.copy(alpha = 0.85f),
                    topLeft = Offset(cx - minDim * 0.032f, cy + headRy * 0.72f),
                    size = Size(minDim * 0.064f, minDim * 0.038f),
                )
            }

            // Articulated Mouth (supports lip-sync, sleepy oval yawn, happy grin, and thinking puckered mouth)
            val activeMouthY = cy + headRy * 0.48f
            val halfMouthW = (minDim * 0.076f) * mouthWidth
            val halfMouthH = (minDim * 0.056f) * mouthOpen

            if (style.trait == AvatarTrait.ROBOT) {
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(cx - minDim * 0.092f, activeMouthY - minDim * 0.024f),
                    size = Size(minDim * 0.184f, minDim * 0.072f),
                    cornerRadius = CornerRadius(minDim * 0.02f, minDim * 0.02f),
                )
                val barCount = 5
                val barGap = minDim * 0.01f
                val barW = minDim * 0.022f
                val totalW = barCount * barW + (barCount - 1) * barGap
                val startX = cx - totalW / 2f
                for (i in 0 until barCount) {
                    val factor = when (i) {
                        0, 4 -> 0.55f
                        1, 3 -> 0.82f
                        else -> 1f
                    }
                    val activeH = if (isSpeaking || isSleepyYawn) {
                        (minDim * 0.054f * mouthOpen * factor).coerceAtLeast(minDim * 0.010f)
                    } else {
                        minDim * 0.008f
                    }
                    drawRoundRect(
                        color = style.accentColor,
                        topLeft = Offset(startX + i * (barW + barGap), activeMouthY + minDim * 0.012f - activeH / 2f),
                        size = Size(barW, activeH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                    )
                }
            } else if (style.trait == AvatarTrait.CHICK_BEAK) {
                val beakW = minDim * 0.105f * mouthWidth
                val beakOpenH = (minDim * 0.056f) * mouthOpen
                val upperBeak = Path().apply {
                    moveTo(cx - beakW, activeMouthY - minDim * 0.012f)
                    quadraticTo(cx, activeMouthY - minDim * 0.065f, cx + beakW, activeMouthY - minDim * 0.012f)
                    quadraticTo(cx, activeMouthY + minDim * 0.012f, cx - beakW, activeMouthY - minDim * 0.012f)
                    close()
                }
                if (mouthOpen > 0.09f) {
                    drawOval(
                        color = Color(0xFF7C2D12),
                        topLeft = Offset(cx - beakW * 0.75f, activeMouthY - minDim * 0.01f),
                        size = Size(beakW * 1.5f, beakOpenH + minDim * 0.015f),
                    )
                }
                val lowerBeak = Path().apply {
                    moveTo(cx - beakW * 0.86f, activeMouthY + beakOpenH * 0.15f)
                    quadraticTo(cx, activeMouthY + minDim * 0.038f + beakOpenH * 1.25f, cx + beakW * 0.86f, activeMouthY + beakOpenH * 0.15f)
                    close()
                }
                drawPath(lowerBeak, color = Color(0xFFEA580C))
                drawPath(upperBeak, color = Color(0xFFF97316))
            } else if (mouthOpen <= 0.09f) {
                val smilePath = Path().apply {
                    if (effectiveBehavior == AvatarBehavior.THINKING && !isSpeaking) {
                        moveTo(cx - halfMouthW * 0.45f, activeMouthY + minDim * 0.008f)
                        quadraticTo(cx, activeMouthY, cx + halfMouthW * 0.55f, activeMouthY - minDim * 0.010f)
                    } else if (style.trait in listOf(AvatarTrait.CAT_EARS, AvatarTrait.PANDA, AvatarTrait.BUNNY, AvatarTrait.BEAR, AvatarTrait.FOX)) {
                        moveTo(cx - halfMouthW * 0.85f, activeMouthY)
                        quadraticTo(cx - halfMouthW * 0.42f, activeMouthY + minDim * 0.026f, cx, activeMouthY - minDim * 0.004f)
                        quadraticTo(cx + halfMouthW * 0.42f, activeMouthY + minDim * 0.026f, cx + halfMouthW * 0.85f, activeMouthY)
                    } else {
                        moveTo(cx - halfMouthW, activeMouthY)
                        quadraticTo(cx, activeMouthY + minDim * 0.026f, cx + halfMouthW, activeMouthY)
                    }
                }
                drawPath(
                    path = smilePath,
                    color = style.lipColor,
                    style = Stroke(width = minDim * 0.015f, cap = StrokeCap.Round),
                )
            } else {
                val mouthPath = Path().apply {
                    moveTo(cx - halfMouthW, activeMouthY)
                    quadraticTo(cx, activeMouthY - halfMouthH * 0.45f, cx + halfMouthW, activeMouthY)
                    quadraticTo(cx, activeMouthY + halfMouthH * 1.48f, cx - halfMouthW, activeMouthY)
                    close()
                }
                drawPath(path = mouthPath, color = Color(0xFF4C0D19))

                if (mouthOpen > 0.25f && !isSleepyYawn) {
                    val teethW = if (style.trait == AvatarTrait.NERD_GLASSES) halfMouthW * 0.48f else halfMouthW * 1.15f
                    val teethH = (halfMouthH * 0.44f).coerceAtMost(minDim * 0.018f)
                    drawRoundRect(
                        color = Color(0xFFFDF8F6),
                        topLeft = Offset(cx - teethW / 2f, activeMouthY - halfMouthH * 0.12f),
                        size = Size(teethW, teethH),
                        cornerRadius = CornerRadius(teethH / 2f, teethH / 2f),
                    )
                }

                if (mouthOpen > 0.52f) {
                    drawOval(
                        color = Color(0xFFE16A7C),
                        topLeft = Offset(cx - halfMouthW * 0.48f, activeMouthY + halfMouthH * 0.35f),
                        size = Size(halfMouthW * 0.96f, halfMouthH * 0.65f),
                    )
                }

                drawPath(
                    path = mouthPath,
                    color = style.lipColor,
                    style = Stroke(width = minDim * 0.012f, cap = StrokeCap.Round),
                )
            }

            if (style.trait in listOf(AvatarTrait.STUDIO_BOB, AvatarTrait.POP_STAR, AvatarTrait.GAMER_HEADSET)) {
                drawCircle(
                    color = style.accentColor,
                    radius = minDim * 0.016f,
                    center = Offset(cx + headRx * 1.02f, cy + minDim * 0.02f),
                )
                val boomPath = Path().apply {
                    moveTo(cx + headRx * 1.02f, cy + minDim * 0.02f)
                    quadraticTo(
                        cx + headRx * 0.92f, activeMouthY + minDim * 0.03f,
                        cx + halfMouthW + minDim * 0.045f, activeMouthY + minDim * 0.015f,
                    )
                }
                drawPath(
                    path = boomPath,
                    color = Color(0xFF94A3B8),
                    style = Stroke(width = minDim * 0.009f, cap = StrokeCap.Round),
                )
                drawCircle(
                    color = if (isSpeaking) style.accentColor else Color(0xFFCBD5E1),
                    radius = minDim * 0.013f,
                    center = Offset(cx + halfMouthW + minDim * 0.045f, activeMouthY + minDim * 0.015f),
                )
            }
        }

        // Gesture-specific Overlay Props (Waving hand, Yawning paw, Thinking bubbles, Gift sparkles, Reading comment lines)
        when (effectiveBehavior) {
            AvatarBehavior.YAWN -> {
                if (!isSpeaking && handRaiseProgress > 0.08f) {
                    val pawX = cx - headRxPublic * 0.30f
                    val pawY = (h * 0.85f) - ((h * 0.85f) - (mouthY + headRyPublic * 0.14f)) * handRaiseProgress
                    drawCuteHand(
                        center = Offset(pawX, pawY),
                        radius = minDim * 0.056f,
                        skin = style.skinBase,
                        shadow = style.skinShadow,
                        accent = style.accentColor,
                        isRobot = style.trait == AvatarTrait.ROBOT,
                    )
                }
            }
            AvatarBehavior.WAVE_HI -> {
                if (handRaiseProgress > 0.08f) {
                    val handCenter = Offset(
                        cx + headRxPublic * 1.48f,
                        cy + headRyPublic * 0.28f - minDim * 0.05f * handRaiseProgress,
                    )
                    rotate(degrees = waveCycle * 22f, pivot = handCenter) {
                        drawCuteHand(
                            center = handCenter,
                            radius = minDim * 0.058f,
                            skin = style.skinBase,
                            shadow = style.skinShadow,
                            accent = style.accentColor,
                            isRobot = style.trait == AvatarTrait.ROBOT,
                        )
                    }
                }
            }
            AvatarBehavior.THINKING -> {
                val baseX = cx + headRxPublic * 1.12f
                val baseY = cy - headRyPublic * 0.45f
                listOf(
                    Triple(0f, 0f, 0.015f),
                    Triple(0.048f, -0.048f, 0.022f),
                    Triple(0.11f, -0.105f, 0.032f),
                ).forEachIndexed { idx, (dx, dy, r) ->
                    val pulse = 0.7f + 0.3f * sin((nodCycle + idx * 0.3f) * PI).toFloat()
                    drawCircle(
                        color = style.accentColor.copy(alpha = 0.75f * pulse),
                        radius = minDim * r,
                        center = Offset(baseX + minDim * dx, baseY + minDim * dy),
                    )
                }
            }
            AvatarBehavior.GIFT_EXCITED -> {
                val sparkleOffsets = listOf(
                    Offset(cx - headRxPublic * 1.48f, cy - headRyPublic * 0.55f),
                    Offset(cx + headRxPublic * 1.48f, cy - headRyPublic * 0.50f),
                    Offset(cx - headRxPublic * 1.28f, cy + headRyPublic * 0.65f),
                    Offset(cx + headRxPublic * 1.28f, cy + headRyPublic * 0.60f),
                )
                sparkleOffsets.forEachIndexed { idx, pos ->
                    val phase = (nodCycle + idx * 0.25f) % 1f
                    val r = minDim * (0.024f + 0.018f * phase)
                    drawFourPointSparkle(
                        center = pos,
                        radius = r,
                        color = if (idx % 2 == 0) Color(0xFFFACC15) else style.accentColor,
                    )
                }
            }
            AvatarBehavior.READ_COMMENTS -> {
                // Subtle floating chat-scan indicator bars on bottom-right corner of avatar
                val boxX = cx + headRxPublic * 1.15f
                val boxY = cy + headRyPublic * 0.38f
                val lineOffset = (chatScanPhase + 1f) * 0.5f * minDim * 0.02f
                drawRoundRect(
                    color = style.accentColor.copy(alpha = 0.24f),
                    topLeft = Offset(boxX - minDim * 0.02f, boxY - minDim * 0.03f),
                    size = Size(minDim * 0.14f, minDim * 0.10f),
                    cornerRadius = CornerRadius(minDim * 0.02f, minDim * 0.02f),
                )
                listOf(0f, 0.028f, 0.056f).forEachIndexed { idx, dy ->
                    val lineW = if (idx == 1) minDim * 0.095f else minDim * 0.07f
                    drawLine(
                        color = if (idx == 1) Color(0xFF22D3EE) else Color.White.copy(alpha = 0.7f),
                        start = Offset(boxX, boxY + minDim * dy - lineOffset * 0.2f),
                        end = Offset(boxX + lineW, boxY + minDim * dy - lineOffset * 0.2f),
                        strokeWidth = minDim * 0.009f,
                        cap = StrokeCap.Round,
                    )
                }
            }
            else -> Unit
        }
    }
}

private fun DrawScope.drawCuteHand(
    center: Offset,
    radius: Float,
    skin: Color,
    shadow: Color,
    accent: Color,
    isRobot: Boolean,
) {
    // Forearm sleeve
    drawLine(
        color = shadow,
        start = Offset(center.x, center.y + radius * 2.2f),
        end = center,
        strokeWidth = radius * 0.85f,
        cap = StrokeCap.Round,
    )
    // Palm
    drawCircle(color = skin, radius = radius, center = center)
    // Cute rounded fingers
    for (angleDeg in listOf(-45f, -15f, 15f, 45f)) {
        val rad = angleDeg * (PI / 180.0)
        val fx = center.x + (radius * 0.92f * sin(rad)).toFloat()
        val fy = center.y - (radius * 0.92f * cos(rad)).toFloat()
        drawCircle(color = skin, radius = radius * 0.34f, center = Offset(fx, fy))
    }
    if (isRobot) {
        drawCircle(color = accent, radius = radius * 0.42f, center = center)
    } else {
        drawCircle(color = accent.copy(alpha = 0.32f), radius = radius * 0.45f, center = center)
    }
}

private fun DrawScope.drawFourPointSparkle(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val inner = radius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}
