package app.sinceus.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.launch

// Verspieltes Design (Vorschau), angelehnt an Material 3 Expressive: weiche Formen statt Kreis und
// Rechteck, eine große Tageszahl, Wellen als Fortschritt und Knöpfe, die beim Antippen federn.
// Gilt nur, wenn LocalExpressive an ist; sonst bleibt alles wie gewohnt.

/** true, wenn das verspielte Design eingeschaltet ist */
val LocalExpressive = staticCompositionLocalOf { false }

/** Weiche Formen. Jede ist ein Radius je Winkel, so lassen sich zwei Formen einfach ineinander überblenden. */
enum class Blob(private val r: (Double) -> Double) {
    Circle({ 0.5 }),
    Cookie({ t -> 0.5 * (0.955 + 0.045 * cos(9 * t)) }),
    Flower({ t -> 0.5 * (0.8 + 0.2 * abs(cos(3 * t)).pow(0.6)) }),
    Clover({ t -> 0.5 * (0.76 + 0.24 * abs(cos(2 * t)).pow(0.7)) }),
    Burst({ t -> 0.5 * (0.86 + 0.14 * cos(12 * t)) }),
    Gem({ t -> 0.5 * (0.9 + 0.1 * cos(5 * t)) }),
    Soft({ t -> 0.5 * (abs(cos(t)).pow(5) + abs(sin(t)).pow(5)).pow(-0.2) }),
    ;

    fun radius(t: Double): Double = r(t)
}

private const val POINTS = 144

/** Form als Compose-Shape: [from] geht mit [progress] (0 bis 1) in [to] über, gedreht um [rotation] Grad */
class BlobShape(
    private val from: Blob,
    private val to: Blob = from,
    private val progress: Float = 0f,
    private val rotation: Float = 0f,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        val cx = size.width / 2
        val cy = size.height / 2
        val turn = rotation / 180.0 * PI
        for (i in 0 until POINTS) {
            val t = i.toDouble() / POINTS * 2 * PI
            val r = from.radius(t) * (1 - progress) + to.radius(t) * progress
            val a = t + turn
            val x = cx + (r * size.width * sin(a)).toFloat()
            val y = cy - (r * size.height * cos(a)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/** Herz als Form, z. B. für den Jahrestag in der Zeitleiste */
object HeartShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(0.5f * w, 0.97f * h)
            cubicTo(0.42f * w, 0.9f * h, 0.02f * w, 0.62f * h, 0.02f * w, 0.32f * h)
            cubicTo(0.02f * w, 0.14f * h, 0.16f * w, 0.02f * h, 0.3f * w, 0.02f * h)
            cubicTo(0.4f * w, 0.02f * h, 0.47f * w, 0.08f * h, 0.5f * w, 0.15f * h)
            cubicTo(0.53f * w, 0.08f * h, 0.6f * w, 0.02f * h, 0.7f * w, 0.02f * h)
            cubicTo(0.84f * w, 0.02f * h, 0.98f * w, 0.14f * h, 0.98f * w, 0.32f * h)
            cubicTo(0.98f * w, 0.62f * h, 0.58f * w, 0.9f * h, 0.5f * w, 0.97f * h)
            close()
        }
        return Outline.Generic(p)
    }
}

/** Abwechselnde Formen für Listen, damit nicht alles gleich aussieht */
fun blobFor(index: Int): Blob = listOf(Blob.Cookie, Blob.Flower, Blob.Clover, Blob.Gem, Blob.Soft, Blob.Burst)[((index % 6) + 6) % 6]

/** Federnde Bewegung wie bei Material 3 Expressive */
fun <T> bouncy() = spring<T>(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)

/**
 * Knopf drückt sich beim Antippen etwas zusammen und federt zurück. [source] muss dieselbe sein wie beim
 * clickable, sonst merkt die Form nichts vom Druck.
 */
@Composable
fun Modifier.springPress(source: MutableInteractionSource): Modifier {
    if (!LocalExpressive.current || !animationsEnabled()) return this
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, bouncy(), label = "press")
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Fläche in einer weichen Form, die beim Antippen kurz in eine andere Form übergeht */
@Composable
fun BlobBox(
    blob: Blob,
    color: Color,
    modifier: Modifier = Modifier,
    morphTo: Blob = Blob.Flower,
    active: Boolean = false,
    rotation: Float = 0f,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val p by animateFloatAsState(if (active) 1f else 0f, bouncy(), label = "morph")
    Box(
        modifier
            .aspectRatio(1f)
            .clip(BlobShape(blob, morphTo, p.coerceIn(-0.2f, 1.2f), rotation + p * 30f))
            .background(color),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** Fortschritt als Welle, wie beim Musikplayer von Android: gefüllter Teil gewellt, Rest gerade */
@Composable
fun WavyProgress(progress: Float, color: Color, track: Color, modifier: Modifier = Modifier, stroke: Dp = 6.dp) {
    val shown = progress.coerceIn(0f, 1f)
    Canvas(modifier) {
        val sw = stroke.toPx()
        val mid = size.height / 2
        val amp = (size.height / 2 - sw / 2).coerceAtLeast(0f).coerceAtMost(sw)
        val wave = sw * 2.4f
        val end = sw / 2 + (size.width - sw) * shown
        val gap = sw * 1.6f
        if (end + gap < size.width - sw / 2) {
            drawLine(track, Offset(end + gap, mid), Offset(size.width - sw / 2, mid), sw, StrokeCap.Round)
        }
        if (shown > 0f) {
            val path = Path()
            var x = sw / 2
            path.moveTo(x, mid)
            while (x <= end) {
                path.lineTo(x, mid + amp * sin(x / wave * PI).toFloat())
                x += 1.5f
            }
            drawPath(path, color, style = Stroke(sw, cap = StrokeCap.Round))
        }
    }
}

/** Ring mit Welle, z. B. für die Sekunden im Live-Zähler */
@Composable
fun WavyRing(progress: Float, color: Color, track: Color, modifier: Modifier = Modifier, stroke: Dp = 7.dp) {
    val shown = progress.coerceIn(0f, 1f)
    Canvas(modifier) {
        val sw = stroke.toPx()
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension / 2 - sw * 1.6f
        drawCircle(track, r, c, style = Stroke(sw))
        val steps = (360 * shown).toInt()
        if (steps > 1) {
            val path = Path()
            for (i in 0..steps) {
                val t = i / 360.0 * 2 * PI
                val rr = r + sw * 0.7f * sin(t * 14).toFloat()
                val x = c.x + (rr * sin(t)).toFloat()
                val y = c.y - (rr * cos(t)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color, style = Stroke(sw, cap = StrokeCap.Round))
        }
    }
}

/** Rundere Ecken für Karten, Dialoge und Felder im verspielten Design */
val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

/** Überschriften fetter und etwas größer, wie bei Material 3 Expressive */
fun expressiveTypography(base: Typography): Typography {
    fun TextStyle.loud(weight: FontWeight, grow: Float = 1.08f) = copy(
        fontWeight = weight,
        fontSize = fontSize * grow,
        lineHeight = lineHeight * grow,
        letterSpacing = (-0.02f * (fontSize.value * grow)).sp,
    )
    return base.copy(
        displayLarge = base.displayLarge.loud(FontWeight.Bold),
        displayMedium = base.displayMedium.loud(FontWeight.Bold),
        displaySmall = base.displaySmall.loud(FontWeight.Bold),
        headlineLarge = base.headlineLarge.loud(FontWeight.Bold),
        headlineMedium = base.headlineMedium.loud(FontWeight.Bold),
        headlineSmall = base.headlineSmall.loud(FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

/**
 * Hülle für das verspielte Design: rundere Formen, fettere Überschriften und alles, was sich antippen lässt,
 * drückt sich kurz zusammen und federt zurück. Ausgeschaltet bleibt alles wie gewohnt.
 */
@Composable
fun ExpressiveTheme(enabled: Boolean, content: @Composable () -> Unit) {
    if (!enabled) {
        CompositionLocalProvider(LocalExpressive provides false, content = content)
        return
    }
    val base = MaterialTheme.typography
    val typography = remember(base) { expressiveTypography(base) }
    val moving = animationsEnabled()
    MaterialTheme(colorScheme = MaterialTheme.colorScheme, typography = typography, shapes = ExpressiveShapes) {
        CompositionLocalProvider(
            LocalExpressive provides true,
            LocalIndication provides if (moving) SpringIndication else ripple(),
            content = content,
        )
    }
}

/** Welle beim Antippen wie gewohnt, dazu drückt sich die Fläche kurz zusammen und federt zurück */
private object SpringIndication : IndicationNodeFactory {
    private val rippleFactory = ripple()
    override fun create(interactionSource: InteractionSource): DelegatableNode = SpringNode(interactionSource, rippleFactory)
    override fun equals(other: Any?): Boolean = other === this
    override fun hashCode(): Int = 7
}

private class SpringNode(private val source: InteractionSource, rippleFactory: IndicationNodeFactory) :
    DelegatingNode(),
    DrawModifierNode {
    private val squash = Animatable(1f)

    init {
        delegate(rippleFactory.create(source))
    }

    override fun onAttach() {
        coroutineScope.launch {
            source.interactions.collect { i ->
                val target = when (i) {
                    is PressInteraction.Press -> 0.96f
                    is PressInteraction.Release, is PressInteraction.Cancel -> 1f
                    else -> null
                }
                if (target != null) {
                    launch { squash.animateTo(target, bouncy()) { invalidateDraw() } }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        val s = squash.value
        if (s == 1f) {
            drawContent()
        } else {
            scale(s) { this@draw.drawContent() }
        }
    }
}

/** Ecken der Karten: im verspielten Design runder */
@Composable
fun cardShape(): Shape = if (LocalExpressive.current) RoundedCornerShape(32.dp) else RoundedCornerShape(24.dp)

/** Wählt im verspielten Design die weiche Form, sonst die gewohnte */
@Composable
fun pickShape(classic: Shape, expressive: Shape): Shape = if (LocalExpressive.current) expressive else classic

/** Symbol in einer bunten Form (verspieltes Design), sonst ein schlichtes Symbol wie bisher */
@Composable
fun ShapedIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, index: Int) {
    if (!LocalExpressive.current) {
        androidx.compose.material3.Icon(icon, null)
        return
    }
    val c = MaterialTheme.colorScheme
    val (bg, fg) = listOf(
        c.primaryContainer to c.onPrimaryContainer,
        c.tertiaryContainer to c.onTertiaryContainer,
        c.secondaryContainer to c.onSecondaryContainer,
    )[((index % 3) + 3) % 3]
    Box(
        Modifier
            .size(40.dp)
            .clip(BlobShape(blobFor(index)))
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Icon(icon, null, tint = fg, modifier = Modifier.size(22.dp))
    }
}
