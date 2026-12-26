package com.universal.autoreply.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val TOTAL_SECONDS = 5.2f
private const val CX = 632f
private const val CY = 612f
private const val R_BIG = 86f
private const val R_BIG_IN = 78f
private const val R_SM = 43f
private const val R_SM_IN = 35f
private const val W_FG = 38f
private const val W_BG = 22f
private const val ARC_R = 515f
private const val ARC_SPAN = 38f
private const val ARC_INSET = 1.0f

private val EASE_DRAW = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
private val EASE_POP = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
private val EASE_OUT = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

private val BIG_REL = listOf(
    0f to -527f, 446f to -262f, 446f to 262f,
    0f to 527f, -446f to 262f, -446f to -262f
)

private val INNER_REL = listOf(
    0f to -264f, 155f to -264f, 232f to -140f, 310f to 0f,
    232f to 140f, 155f to 264f, 0f to 264f, -155f to 264f,
    -232f to 140f, -310f to 0f, -232f to -140f, -155f to -264f
)

private val INNER_RING = listOf(
    11 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 5,
    5 to 7, 7 to 8, 8 to 9, 9 to 10, 10 to 11
)

private data class BandSpec(
    val fgPath: Path,
    val bgPath: Path,
    val t0: Float,
    val dur: Float,
    val bgDelay: Float = 0.22f
)

private fun progress(t: Float, start: Float, duration: Float, easing: CubicBezierEasing): Float {
    val raw = ((t - start) / duration).coerceIn(0f, 1f)
    return easing.transform(raw)
}

private fun segPath(a: Offset, b: Offset): Path = Path().apply {
    moveTo(a.x, a.y)
    lineTo(b.x, b.y)
}

private fun arcPath(center: Offset, radius: Float, startDeg: Float, sweepDeg: Float): Path = Path().apply {
    val rect = Rect(
        left = center.x - radius,
        top = center.y - radius,
        right = center.x + radius,
        bottom = center.y + radius
    )
    addArc(rect, startDeg, sweepDeg)
}

/**
 * Port nativo en Jetpack Compose de la animación SVG de NexoBot.
 * Dibuja únicamente la figura (sin fondo, sin relleno hexagonal externo ni panel de controles).
 */
@Composable
fun AnimatedNexoBotLogo(
    lineColor: Color,
    fillColor: Color,
    modifier: Modifier = Modifier,
    replayOnTap: Boolean = true
) {
    val time = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val pathMeasure = remember { PathMeasure() }
    val segmentOut = remember { Path() }

    LaunchedEffect(Unit) {
        time.snapTo(0f)
        time.animateTo(
            targetValue = TOTAL_SECONDS,
            animationSpec = tween(durationMillis = (TOTAL_SECONDS * 1000).toInt(), easing = LinearEasing)
        )
    }

    val clickableModifier = if (replayOnTap) {
        modifier.clickable(
            indication = null,
            interactionSource = remember { MutableInteractionSource() }
        ) {
            scope.launch {
                time.snapTo(0f)
                time.animateTo(
                    targetValue = TOTAL_SECONDS,
                    animationSpec = tween(durationMillis = (TOTAL_SECONDS * 1000).toInt(), easing = LinearEasing)
                )
            }
        }
    } else modifier

    Canvas(modifier = clickableModifier) {
        val t = time.value
        val scale = min(size.width / 1200f, size.height / 1300f)
        val offsetX = (size.width - 1200f * scale) / 2f - 32f * scale
        val offsetY = (size.height - 1300f * scale) / 2f + 38f * scale

        fun mapPt(rx: Float, ry: Float): Offset =
            Offset(offsetX + (CX + rx) * scale, offsetY + (CY + ry) * scale)

        val center = Offset(offsetX + CX * scale, offsetY + CY * scale)
        val big = BIG_REL.map { mapPt(it.first, it.second) }
        val inner = INNER_REL.map { mapPt(it.first, it.second) }

        val bands = mutableListOf<BandSpec>()

        // Aristas del hexágono exterior
        for (j in 0 until 6) {
            val d = segPath(big[j], big[(j + 1) % 6])
            bands.add(BandSpec(d, d, 1.95f + j * 0.06f, 0.8f))
        }
        // Radios
        for (j in 0 until 6) {
            listOf(-1, 0, 1).forEachIndexed { i, o ->
                val k = (2 * j + o + 12) % 12
                val d = segPath(big[j], inner[k])
                bands.add(BandSpec(d, d, 2.05f + (j * 3 + i) * 0.045f, 0.7f))
            }
        }
        // Anillo interior
        INNER_RING.forEachIndexed { i, (a, b) ->
            val d = segPath(inner[a], inner[b])
            bands.add(BandSpec(d, d, 2.3f + i * 0.05f, 0.8f))
        }
        // Triángulos entrelazados {12/4}
        for (k in 0 until 12) {
            val d = segPath(inner[k], inner[(k + 4) % 12])
            bands.add(BandSpec(d, d, 2.45f + k * 0.06f, 0.9f))
        }
        // Arcos exteriores
        for (i in 0 until 6) {
            val c = -120f + i * 60f
            val h = ARC_SPAN / 2f
            val fgArc = arcPath(center, ARC_R * scale, c - h, ARC_SPAN)
            val bgArc = arcPath(center, ARC_R * scale, c - h + ARC_INSET, ARC_SPAN - ARC_INSET * 2f)
            bands.add(BandSpec(fgArc, bgArc, 3.0f + i * 0.07f, 0.95f))
        }

        // Capa 1: contornos de bandas (línea)
        val fgStroke = Stroke(width = W_FG * scale, cap = StrokeCap.Butt)
        bands.forEach { b ->
            val p = progress(t, b.t0, b.dur, EASE_DRAW)
            if (p > 0f) {
                drawPartialPath(b.fgPath, p, lineColor, fgStroke, pathMeasure, segmentOut)
            }
        }

        // Capa 2: relleno interior de bandas
        val bgStroke = Stroke(width = W_BG * scale, cap = StrokeCap.Butt)
        bands.forEach { b ->
            val p = progress(t, b.t0 + b.bgDelay, b.dur, EASE_DRAW)
            if (p > 0f) {
                drawPartialPath(b.bgPath, p, fillColor, bgStroke, pathMeasure, segmentOut)
            }
        }

        // Capa 3: nodos exteriores (contorno)
        big.forEachIndexed { j, pt ->
            val s = nodeScale(t, s0 = 0.14f, tPop = 0.2f + j * 0.14f, tGrow = 3.15f + j * 0.05f)
            if (s > 0f) {
                drawCircle(color = lineColor, radius = R_BIG * scale * s, center = pt)
            }
        }
        inner.forEachIndexed { k, pt ->
            val s = nodeScale(t, s0 = 0.21f, tPop = 0.95f + k * 0.07f, tGrow = 3.2f + k * 0.03f)
            if (s > 0f) {
                drawCircle(color = lineColor, radius = R_SM * scale * s, center = pt)
            }
        }

        // Capa 4: interior de nodos (relleno)
        big.forEachIndexed { j, pt ->
            val tGrow = 3.15f + j * 0.05f
            val s = progress(t, tGrow + 0.35f, 0.6f, EASE_OUT)
            if (s > 0f) {
                drawCircle(color = fillColor, radius = R_BIG_IN * scale * s, center = pt)
            }
        }
        inner.forEachIndexed { k, pt ->
            val tGrow = 3.2f + k * 0.03f
            val s = progress(t, tGrow + 0.35f, 0.6f, EASE_OUT)
            if (s > 0f) {
                drawCircle(color = fillColor, radius = R_SM_IN * scale * s, center = pt)
            }
        }
    }
}

private fun nodeScale(t: Float, s0: Float, tPop: Float, tGrow: Float): Float {
    return when {
        t < tPop -> 0f
        t < tPop + 0.5f -> s0 * progress(t, tPop, 0.5f, EASE_POP)
        t < tGrow -> s0
        t < tGrow + 0.7f -> s0 + (1f - s0) * progress(t, tGrow, 0.7f, EASE_OUT)
        else -> 1f
    }
}

private fun DrawScope.drawPartialPath(
    source: Path,
    fraction: Float,
    color: Color,
    stroke: Stroke,
    measure: PathMeasure,
    outPath: Path
) {
    measure.setPath(source, false)
    val length = measure.length
    if (length <= 0f) return
    outPath.reset()
    measure.getSegment(0f, length * fraction, outPath, true)
    drawPath(path = outPath, color = color, style = stroke)
}
