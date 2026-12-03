package com.jabulile.zaka.ui.splash

import com.jabulile.zaka.ui.components.zakaGlow
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jabulile.zaka.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Timings, in one place because the sound is cut against them. The chime in
 * res/raw/coin_chime.wav has its shimmer across the spin and its strike at
 * 650ms, so moving SPIN_MILLIS means regenerating the sound.
 */
private const val SPIN_MILLIS = 1250
private const val WORD_DELAY_MILLIS = 620
private const val WORD_MILLIS = 700
private const val HAND_OVER_MILLIS = 1900L

private val Nickel = Color(0xFFC3C9CF)
private val NickelDark = Color(0xFF9AA2AA)
private val Brass = Color(0xFFC8922F)
private val BrassDark = Color(0xFFBC8A2C)
private val Ink = Color(0xFF4A3410)
private val Paper = Color(0xFFFBF8F3)

/** The rand series' colour language. Not reproductions of any note. */
private val NoteColours = listOf(
    Triple(Color(0xFF3E7A52), Color(0xFF58A06C), Color(0xFF2F6342)),
    Triple(Color(0xFF8A5A2E), Color(0xFFB07C45), Color(0xFF6E4522)),
    Triple(Color(0xFF9B3530), Color(0xFFC25A4E), Color(0xFF7C2824)),
    Triple(Color(0xFF2F5E8C), Color(0xFF4C85B8), Color(0xFF24496E)),
    Triple(Color(0xFFB06A1E), Color(0xFFD79140), Color(0xFF8C5115)),
)

private data class NotePlacement(
    val x: Int,
    val y: Int,
    val rotation: Float,
    val alpha: Float,
)

private val NotePlacements = listOf(
    NotePlacement(-54, -230, -13f, .62f),
    NotePlacement(176, -138, 9f, .56f),
    NotePlacement(-86, 4, 6f, .54f),
    NotePlacement(150, 114, -8f, .52f),
    NotePlacement(-30, 240, 12f, .54f),
)

/**
 * The launch screen: a rand coin falls, turns three times and lands, and a
 * chime strikes as it does.
 *
 * This is not the platform [androidx.core.splashscreen.SplashScreen], which
 * allows about a second of animated icon and no sound at all. It is an
 * ordinary composable shown before the app, which is what carrying audio
 * costs: the window splash still runs first so there is no white flash, and
 * hands straight over to this.
 *
 * [onFinished] is called once, after [HAND_OVER_MILLIS].
 */
@Composable
fun SplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val animated = remember(context) { context.animationsAreOn() }
    val description = stringResource(R.string.splash_description)

    val drop = remember { Animatable(if (animated) 0f else 1f) }
    val word = remember { Animatable(if (animated) 0f else 1f) }

    LaunchedEffect(Unit) {
        // Sound first: it is cut against the animation, so a frame spent
        // starting the player would put the strike behind the landing.
        context.playChime()

        if (animated) {
            launch {
                drop.animateTo(1f, tween(SPIN_MILLIS, easing = CubicBezierEasing(.15f, .6f, .25f, 1f)))
            }
            launch {
                delay(WORD_DELAY_MILLIS.toLong())
                word.animateTo(1f, tween(WORD_MILLIS, easing = LinearEasing))
            }
        }

        delay(HAND_OVER_MILLIS)
        onFinished()
    }

    val progress = drop.value
    val spin = -1080f * (1f - progress)
    val facingFront = cos(spin * PI / 180.0) >= 0

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Paper)
            .zakaGlow()
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        BanknoteBed(appearing = progress)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(152.dp)
                    .graphicsLayer {
                        translationY = (-215f * (1f - progress)) * density.density
                        val overshoot = sin(progress * PI).toFloat() * .07f
                        val scale = .68f + .32f * progress + overshoot
                        scaleX = scale
                        scaleY = scale
                        alpha = (progress * 6f).coerceAtMost(1f)
                    },
                contentAlignment = Alignment.Center,
            ) {
                CoinFace(
                    spin = spin,
                    visible = facingFront,
                    face = true,
                )
                CoinFace(
                    spin = spin + 180f,
                    visible = !facingFront,
                    face = false,
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = word.value
                    translationY = (1f - word.value) * 18f * density.density
                },
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    fontSize = 45.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2A2016),
                )
                Text(
                    text = stringResource(R.string.splash_tagline),
                    fontSize = 13.sp,
                    letterSpacing = 1.7.sp,
                    color = Color(0xFF8A6B3D),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** One side of the coin. [face] draws the R; the reverse is engraving. */
@Composable
private fun CoinFace(spin: Float, visible: Boolean, face: Boolean) {
    val density = LocalDensity.current
    Box(
        modifier = Modifier
            .size(152.dp)
            .graphicsLayer {
                rotationY = spin
                cameraDistance = 12f * density.density
                alpha = if (visible) 1f else 0f
            }
            .clip(CircleShape)
            .background(Nickel),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            // The milled edge: a flute every 5.2 degrees, as on an R5.
            val radius = size.minDimension / 2f
            val centre = Offset(size.width / 2f, size.height / 2f)
            repeat(69) { i ->
                val angle = i * 2.0 * PI / 69.0
                drawLine(
                    color = NickelDark,
                    start = centre + Offset(
                        (cos(angle) * radius * .93f).toFloat(),
                        (sin(angle) * radius * .93f).toFloat(),
                    ),
                    end = centre + Offset(
                        (cos(angle) * radius).toFloat(),
                        (sin(angle) * radius).toFloat(),
                    ),
                    strokeWidth = 3f,
                )
            }
            drawCircle(
                color = if (face) Brass else BrassDark,
                radius = radius * .79f,
                center = centre,
            )
            if (!face) {
                repeat(75) { i ->
                    val angle = i * 2.0 * PI / 75.0
                    drawLine(
                        color = Ink.copy(alpha = .30f),
                        start = centre + Offset(
                            (cos(angle) * radius * .30f).toFloat(),
                            (sin(angle) * radius * .30f).toFloat(),
                        ),
                        end = centre + Offset(
                            (cos(angle) * radius * .66f).toFloat(),
                            (sin(angle) * radius * .66f).toFloat(),
                        ),
                        strokeWidth = 2f,
                    )
                }
            }
        }
        if (face) {
            Text(
                text = "R",
                fontSize = 77.sp,
                fontWeight = FontWeight.Bold,
                color = Ink,
            )
        }
    }
}

/**
 * The bed of notes behind the coin.
 *
 * Deliberately not reproductions. The Reserve Bank restricts reproducing the
 * designs of rand notes, so these are overlapping tilted bands in the series'
 * own colours, with a guilloche rosette of the kind engraved under a portrait,
 * washed over with paper so nothing competes with the coin.
 */
@Composable
private fun BanknoteBed(appearing: Float) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(appearing),
        contentAlignment = Alignment.Center,
    ) {
        NotePlacements.forEachIndexed { index, placement ->
            val (start, middle, end) = NoteColours[index]
            Box(
                modifier = Modifier
                    .offset(x = placement.x.dp, y = placement.y.dp)
                    .size(width = 268.dp, height = 134.dp)
                    .rotate(placement.rotation)
                    .alpha(placement.alpha)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(listOf(start, middle, end))),
            )
        }

        Canvas(Modifier.size(420.dp).alpha(.22f)) {
            val centre = Offset(size.width / 2f, size.height / 2f)
            val outer = size.minDimension / 2f
            repeat(120) { i ->
                val angle = i * 2.0 * PI / 120.0
                drawLine(
                    color = Color(0xFF8A6B3D),
                    start = centre + Offset(
                        (cos(angle) * outer * .42f).toFloat(),
                        (sin(angle) * outer * .42f).toFloat(),
                    ),
                    end = centre + Offset(
                        (cos(angle) * outer).toFloat(),
                        (sin(angle) * outer).toFloat(),
                    ),
                    strokeWidth = 2f,
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    // Light enough to let the notes read. The first pass
                    // was .42 to .88 and washed them out to nothing on a
                    // real screen, which the canvas mock-up had not shown.
                    Brush.radialGradient(
                        0f to Paper.copy(alpha = .20f),
                        .58f to Paper.copy(alpha = .58f),
                        1f to Paper.copy(alpha = .92f),
                    ),
                ),
        )
    }
}

/**
 * Plays the chime, unless the phone is telling us not to.
 *
 * There is no setting for this: it plays on every cold start. The one thing
 * respected is the ringer, because an app that talks over a phone set to
 * silent is an app people uninstall in a meeting.
 */
private fun Context.playChime() {
    val audio = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
    if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return

    runCatching {
        MediaPlayer.create(this, R.raw.coin_chime)?.apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            setOnCompletionListener { it.release() }
            start()
        }
    }
}

/**
 * Whether the device wants animation at all.
 *
 * Someone who has turned animations off in Developer options or in
 * accessibility settings has said so about every app, and a bouncing coin is
 * exactly what they turned off.
 */
private fun Context.animationsAreOn(): Boolean =
    runCatching {
        Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }.getOrDefault(true)
