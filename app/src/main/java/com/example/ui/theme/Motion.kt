package com.example.ui.theme

import android.app.ActivityManager
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Central motion tokens for QuizForge.
 * Every animation in the app pulls from these specs for cohesive, spring-driven feel.
 */
object ForgeMotion {
    const val DurationFast = 150
    const val DurationMedium = 280
    const val DurationSlow = 450
    const val DurationReducedFade = 120
    const val StaggerDelayMs = 45

    val EasingStandard: Easing = FastOutSlowInEasing
    val EasingDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EasingAccelerate: Easing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

    fun <T> snappySpring(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessMedium
    )

    fun <T> smoothSpring(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.86f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> bouncySpring(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.56f,
        stiffness = 380f
    )

    fun <T> pressReleaseSpring(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.58f,
        stiffness = 520f
    )

    fun <T> reducedMotionTween(): FiniteAnimationSpec<T> = tween(
        durationMillis = DurationReducedFade,
        easing = EasingStandard
    )
}

val LocalReducedMotion = staticCompositionLocalOf { false }
val LocalAppForeground = staticCompositionLocalOf { true }
val LocalLowRamMode = staticCompositionLocalOf { false }

private fun readReducedMotionSetting(context: Context): Boolean {
    return try {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        scale == 0f
    } catch (_: Exception) {
        false
    }
}

/**
 * Live-observes Android's system "Remove animations" / animator_duration_scale setting
 * both via ContentObserver and on ON_RESUME so toggling system settings updates immediately.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var reducedMotion by remember(context) {
        mutableStateOf(readReducedMotionSetting(context))
    }

    DisposableEffect(context, lifecycleOwner) {
        val resolver = context.contentResolver
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reducedMotion = readReducedMotionSetting(context)
            }
        }
        try {
            val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
            if (uri != null) {
                resolver.registerContentObserver(uri, false, observer)
            }
        } catch (_: Exception) {}

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reducedMotion = readReducedMotionSetting(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            try {
                resolver.unregisterContentObserver(observer)
            } catch (_: Exception) {}
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
        }
    }

    return reducedMotion
}

@Composable
fun rememberAppForeground(): Boolean {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isForeground by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> isForeground = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    return isForeground
}

@Composable
fun rememberLowRamDevice(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            am?.isLowRamDevice == true
        } catch (_: Exception) {
            false
        }
    }
}

/**
 * Spring press-feedback modifier:
 * - On press: scales down to ~0.96 with a slight brightness/alpha shift.
 * - On release: springs back with a gentle overshoot.
 * - Respects reduced-motion by substituting a subtle calm opacity change.
 * - Uses graphicsLayer so animations stay off the composition/layout pass (60 fps).
 */
fun Modifier.forgePressFeedback(
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    interactionSource: MutableInteractionSource? = null,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val resolvedSource = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by resolvedSource.collectIsPressedAsState()

    val targetScale = if (isPressed && enabled && !reducedMotion) pressedScale else 1f
    val targetAlpha = if (isPressed && enabled) 0.91f else 1f

    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (reducedMotion) {
            ForgeMotion.reducedMotionTween()
        } else if (isPressed) {
            ForgeMotion.snappySpring()
        } else {
            ForgeMotion.pressReleaseSpring()
        },
        label = "ForgePressScale"
    )

    val alpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 90),
        label = "ForgePressAlpha"
    )

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            enabled = enabled,
            interactionSource = resolvedSource,
            indication = null,
            onClick = onClick
        )
    } else {
        Modifier
    }

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
        }
        .then(clickableModifier)
}

/**
 * Staggered fade + rise-in entrance for lists and card groups.
 * Uses graphicsLayer for zero-recomposition frame updates and respects reduced motion.
 */
fun Modifier.forgeStaggeredEntrance(
    index: Int,
    visible: Boolean = true,
    slideOffsetPx: Float = 28f
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val alphaAnim = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val translationAnim = remember { Animatable(if (reducedMotion) 0f else slideOffsetPx) }

    LaunchedEffect(visible, reducedMotion) {
        if (!visible) return@LaunchedEffect
        if (reducedMotion) {
            alphaAnim.snapTo(1f)
            translationAnim.snapTo(0f)
        } else {
            val cappedIndex = index.coerceIn(0, 10)
            delay((cappedIndex * ForgeMotion.StaggerDelayMs).toLong())
            launch {
                alphaAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = ForgeMotion.DurationMedium,
                        easing = ForgeMotion.EasingDecelerate
                    )
                )
            }
            launch {
                translationAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = ForgeMotion.smoothSpring()
                )
            }
        }
    }

    this.graphicsLayer {
        alpha = alphaAnim.value
        translationY = translationAnim.value
    }
}

/**
 * Smooth animated integer counter for XP, streaks, and stat tiles.
 */
@Composable
fun rememberAnimatedInt(
    targetValue: Int,
    label: String = "AnimatedCounter"
): State<Int> {
    val reducedMotion = LocalReducedMotion.current
    return animateIntAsState(
        targetValue = targetValue,
        animationSpec = if (reducedMotion) {
            ForgeMotion.reducedMotionTween()
        } else {
            tween(durationMillis = ForgeMotion.DurationSlow, easing = ForgeMotion.EasingDecelerate)
        },
        label = label
    )
}
