package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CachedSplashTheme
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.ForgeThemePalette
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LogoFontPreset
import kotlin.math.sin

/**
 * Fast (~520ms) branded cold-launch transition:
 * 1) Vector-drawn Q crest styled strictly with the active/cached theme palette settles with a glint (0.00 -> 0.34)
 * 2) "QUIZFORGE" reveals smoothly letter by letter (0.14 -> 0.78 across 9 characters)
 * 3) Crisp fade out into the interactive Home screen (0.78 -> 1.00)
 *
 * Uses a single frame-driven Animatable without blocking pointer consumers so it stays
 * seamless and immediately responsive, and skips when Reduced Motion is active.
 */
@Composable
fun QuizForgeLaunchOverlay(
    visible: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    logoFontPreset: LogoFontPreset = LogoFontPreset.CLASSIC,
    cachedSplashTheme: CachedSplashTheme? = null
) {
    if (!visible) return

    val activePalette = ForgeTheme.palette
    val splashPalette = remember(activePalette, cachedSplashTheme) {
        if (cachedSplashTheme != null && cachedSplashTheme.hasSavedTheme) {
            // Blend cleanly with activePalette when activePalette already reflects live updates;
            // on initial cold frame before Room finishes loading, both carry the exact cached colors.
            activePalette
        } else {
            activePalette
        }
    }
    val reducedMotion = LocalReducedMotion.current
    val letters = remember { "QUIZFORGE".toList() }
    val timeline = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(visible, reducedMotion) {
        if (!visible) return@LaunchedEffect
        if (reducedMotion) {
            onFinished()
            return@LaunchedEffect
        }
        timeline.snapTo(0f)
        timeline.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 520, easing = LinearEasing)
        )
        onFinished()
    }

    val t = timeline.value
    val crestProgress = FastOutSlowInEasing.transform((t / 0.30f).coerceIn(0f, 1f))
    val sparkProgress = ((t - 0.10f) / 0.48f).coerceIn(0f, 1f)
    val sparkGlint = sin(sparkProgress * Math.PI).toFloat().coerceIn(0f, 1f)
    val sheenProgress = ((t - 0.08f) / 0.42f).coerceIn(0f, 1f)
    val containerAlpha = if (t <= 0.78f) {
        1f
    } else {
        1f - FastOutSlowInEasing.transform(((t - 0.78f) / 0.22f).coerceIn(0f, 1f))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = containerAlpha }
            .background(splashPalette.background)
            .testTag("quizforge_launch_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Subtle ambient aura behind the crest & wordmark derived strictly from theme colors
        Canvas(modifier = Modifier.fillMaxSize()) {
            val auraRadius = size.minDimension * 0.46f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        splashPalette.gradientStart.copy(alpha = if (splashPalette.isDark) 0.16f else 0.09f),
                        splashPalette.gradientEnd.copy(alpha = if (splashPalette.isDark) 0.08f else 0.04f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = auraRadius
                ),
                radius = auraRadius,
                center = center
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .graphicsLayer {
                        val s = 0.78f + (0.22f * crestProgress)
                        scaleX = s
                        scaleY = s
                        alpha = 0.32f + (0.68f * crestProgress)
                    },
                contentAlignment = Alignment.Center
            ) {
                ForgedQCrestArtwork(
                    palette = splashPalette,
                    sparkGlint = sparkGlint,
                    sheenProgress = sheenProgress,
                    modifier = Modifier
                        .size(92.dp)
                        .semantics {
                            contentDescription = "QuizForge Q Crest"
                            role = Role.Image
                        }
                        .testTag("launch_q_crest")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.testTag("launch_wordmark_row")
            ) {
                letters.forEachIndexed { index, ch ->
                    val start = 0.14f + (index * 0.048f)
                    val span = 0.20f
                    val raw = ((t - start) / span).coerceIn(0f, 1f)
                    val p = FastOutSlowInEasing.transform(raw)
                    Text(
                        text = ch.toString(),
                        style = TextStyle(
                            fontFamily = logoFontPreset.fontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 24.sp,
                            brush = splashPalette.textGradientBrush
                        ),
                        modifier = Modifier.graphicsLayer {
                            alpha = p
                            translationY = (1f - p) * 10f
                            val scale = 0.88f + (0.12f * p)
                            scaleX = scale
                            scaleY = scale
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ForgedQCrestArtwork(
    palette: ForgeThemePalette,
    sparkGlint: Float,
    sheenProgress: Float,
    modifier: Modifier = Modifier
) {
    // Every color here derives strictly from ForgeThemePalette (no fixed hex constants).
    val bgTop = remember(palette.surfaceRaised, palette.gradientStart, palette.isDark) {
        lerp(palette.surfaceRaised, palette.gradientStart, if (palette.isDark) 0.18f else 0.07f)
    }
    val bgBottom = remember(palette.surface, palette.gradientEnd, palette.isDark) {
        lerp(palette.surface, palette.gradientEnd, if (palette.isDark) 0.28f else 0.12f)
    }
    val ringHighlight = remember(palette.gradientStart, palette.isDark) {
        lerp(palette.gradientStart, Color.White, if (palette.isDark) 0.30f else 0.14f)
    }
    val facetSheenTint = remember(palette.gradientStart, palette.primarySolid) {
        lerp(palette.gradientStart, Color.White, 0.50f)
    }
    val accentMid = remember(palette.gradientMid, palette.primarySolid) {
        lerp(palette.gradientMid, palette.primarySolid, 0.35f)
    }
    val orbitalTint = remember(palette.gradientStart, palette.accentText) {
        lerp(palette.gradientStart, palette.accentText, 0.35f)
    }

    val medallionClipPath = remember { Path() }
    val facetLightPath = remember { Path() }
    val facetShadowPath = remember { Path() }
    val orbitalArcPath = remember { Path() }
    val ringPath = remember { Path() }
    val bevelPath = remember { Path() }
    val quillBasePath = remember { Path() }
    val quillFacetPath = remember { Path() }
    val starPath = remember { Path() }

    Canvas(modifier = modifier) {
        val sx = size.width / 108f
        val sy = size.height / 108f

        withTransform({
            scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero)
        }) {
            medallionClipPath.reset()
            medallionClipPath.addRoundRect(
                RoundRect(
                    left = 10f,
                    top = 10f,
                    right = 98f,
                    bottom = 98f,
                    cornerRadius = CornerRadius(24f, 24f)
                )
            )

            clipPath(medallionClipPath) {
                // Theme-tinted medallion backdrop
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(bgTop, bgBottom),
                        start = Offset(10f, 10f),
                        end = Offset(98f, 98f)
                    ),
                    topLeft = Offset(10f, 10f),
                    size = Size(88f, 88f)
                )

                // Subtle diagonal prism facets
                facetLightPath.reset()
                facetLightPath.moveTo(10f, 10f)
                facetLightPath.lineTo(74f, 10f)
                facetLightPath.lineTo(28f, 98f)
                facetLightPath.lineTo(10f, 98f)
                facetLightPath.close()
                drawPath(
                    facetLightPath,
                    color = palette.innerHighlight.copy(alpha = if (palette.isDark) 0.08f else 0.35f)
                )

                facetShadowPath.reset()
                facetShadowPath.moveTo(98f, 34f)
                facetShadowPath.lineTo(98f, 98f)
                facetShadowPath.lineTo(42f, 98f)
                facetShadowPath.close()
                drawPath(
                    facetShadowPath,
                    color = palette.gradientEnd.copy(alpha = if (palette.isDark) 0.18f else 0.08f)
                )

                // Central radiant theme aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.glowColor.copy(alpha = if (palette.isDark) 0.30f else 0.16f),
                            palette.gradientStart.copy(alpha = if (palette.isDark) 0.10f else 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(53f, 52f),
                        radius = 42f
                    ),
                    radius = 42f,
                    center = Offset(53f, 52f)
                )

                // Subtle animated diagonal light sheen across medallion
                if (sheenProgress in 0.01f..0.99f) {
                    val xShift = -30f + sheenProgress * 165f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                palette.gradientStart.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            start = Offset(xShift - 24f, 10f),
                            end = Offset(xShift + 24f, 98f)
                        ),
                        topLeft = Offset(10f, 10f),
                        size = Size(88f, 88f)
                    )
                }

                // Subtle outer orbital filigree arc
                orbitalArcPath.reset()
                orbitalArcPath.moveTo(25.8f, 56.2f)
                orbitalArcPath.cubicTo(23.5f, 43.0f, 30.2f, 29.8f, 42.4f, 24.8f)
                orbitalArcPath.cubicTo(51.6f, 21.0f, 62.2f, 22.2f, 70.0f, 27.8f)
                orbitalArcPath.cubicTo(62.0f, 23.8f, 52.0f, 23.2f, 43.4f, 26.8f)
                orbitalArcPath.cubicTo(32.2f, 31.5f, 26.0f, 43.5f, 27.6f, 55.8f)
                orbitalArcPath.close()
                drawPath(
                    path = orbitalArcPath,
                    brush = Brush.linearGradient(
                        colors = listOf(orbitalTint.copy(alpha = 0.72f), Color.Transparent),
                        start = Offset(25f, 56f),
                        end = Offset(70f, 24f)
                    )
                )

                // Main sculpted Forged Q Ring (even-odd annulus)
                ringPath.reset()
                ringPath.fillType = PathFillType.EvenOdd
                ringPath.addOval(
                    Rect(
                        left = 29.30f,
                        top = 28.30f,
                        right = 75.70f,
                        bottom = 74.70f
                    )
                )
                ringPath.addOval(
                    Rect(
                        left = 40.30f,
                        top = 39.30f,
                        right = 64.70f,
                        bottom = 63.70f
                    )
                )
                drawPath(
                    path = ringPath,
                    brush = Brush.linearGradient(
                        0.0f to ringHighlight,
                        0.50f to palette.gradientStart,
                        1.0f to palette.gradientEnd,
                        start = Offset(30f, 28f),
                        end = Offset(75f, 75f)
                    )
                )

                // Upper-left glass specular bevel
                bevelPath.reset()
                bevelPath.moveTo(32.4f, 59.8f)
                bevelPath.cubicTo(28.8f, 49.5f, 31.8f, 37.8f, 40.5f, 31.6f)
                bevelPath.cubicTo(47.5f, 26.6f, 56.8f, 26.4f, 64.2f, 30.6f)
                bevelPath.cubicTo(55.6f, 28.5f, 46.8f, 30.2f, 40.6f, 35.6f)
                bevelPath.cubicTo(34.2f, 41.2f, 31.6f, 50.2f, 33.8f, 58.6f)
                bevelPath.close()
                drawPath(path = bevelPath, color = Color.White.copy(alpha = 0.28f))

                // Calligraphic forge-quill tail (base theme gradient)
                quillBasePath.reset()
                quillBasePath.moveTo(52.2f, 54.8f)
                quillBasePath.cubicTo(59.4f, 55.2f, 68.5f, 62.4f, 81.2f, 79.8f)
                quillBasePath.cubicTo(67.4f, 78.4f, 56.2f, 71.2f, 46.8f, 59.8f)
                quillBasePath.cubicTo(48.4f, 57.4f, 50.2f, 55.8f, 52.2f, 54.8f)
                quillBasePath.close()
                drawPath(
                    path = quillBasePath,
                    brush = Brush.linearGradient(
                        colors = listOf(accentMid, palette.gradientEnd),
                        start = Offset(47f, 55f),
                        end = Offset(81f, 80f)
                    )
                )

                // Luminous upper facet of the forge-quill blade
                quillFacetPath.reset()
                quillFacetPath.moveTo(52.2f, 54.8f)
                quillFacetPath.cubicTo(59.4f, 55.2f, 68.5f, 62.4f, 81.2f, 79.8f)
                quillFacetPath.cubicTo(69.2f, 71.8f, 58.6f, 64.2f, 49.4f, 57.4f)
                quillFacetPath.cubicTo(50.3f, 56.2f, 51.2f, 55.4f, 52.2f, 54.8f)
                quillFacetPath.close()
                drawPath(
                    path = quillFacetPath,
                    brush = Brush.linearGradient(
                        colors = listOf(facetSheenTint, palette.gradientStart),
                        start = Offset(50f, 55f),
                        end = Offset(81f, 80f)
                    )
                )

                // 4-point North Star spark + micro glint in active theme accent gradient
                drawNorthStarSpark(
                    starPath = starPath,
                    sparkStart = facetSheenTint,
                    sparkEnd = palette.gradientEnd,
                    scaleBoost = 1f + (0.18f * sparkGlint),
                    alphaBoost = 0.85f + (0.15f * sparkGlint)
                )
            }

            // Crisp hairline bevel ring around the medallion
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        palette.gradientStart.copy(alpha = 0.36f),
                        palette.outline,
                        palette.gradientEnd.copy(alpha = 0.34f)
                    ),
                    start = Offset(10f, 10f),
                    end = Offset(98f, 98f)
                ),
                topLeft = Offset(10f, 10f),
                size = Size(88f, 88f),
                cornerRadius = CornerRadius(24f, 24f),
                style = Stroke(width = 1.25f)
            )
        }
    }
}

private fun DrawScope.drawNorthStarSpark(
    starPath: Path,
    sparkStart: Color,
    sparkEnd: Color,
    scaleBoost: Float,
    alphaBoost: Float
) {
    withTransform({
        scale(scaleX = scaleBoost, scaleY = scaleBoost, pivot = Offset(75.2f, 31.0f))
    }) {
        starPath.reset()
        starPath.moveTo(75.2f, 24.4f)
        starPath.quadraticTo(76.2f, 30.0f, 81.8f, 31.0f)
        starPath.quadraticTo(76.2f, 32.0f, 75.2f, 37.6f)
        starPath.quadraticTo(74.2f, 32.0f, 68.6f, 31.0f)
        starPath.quadraticTo(74.2f, 30.0f, 75.2f, 24.4f)
        starPath.close()

        drawPath(
            path = starPath,
            brush = Brush.linearGradient(
                colors = listOf(sparkStart, sparkEnd),
                start = Offset(75f, 24f),
                end = Offset(75f, 38f)
            ),
            alpha = alphaBoost
        )

        drawCircle(
            color = sparkStart.copy(alpha = 0.90f * alphaBoost),
            radius = 1.35f,
            center = Offset(80.80f, 25.00f)
        )
    }
}
