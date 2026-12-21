package app.sinceus.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.sinceus.data.DEFAULT_FOCUS_Y
import app.sinceus.data.LoveSettings
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.adjust_crop
import app.sinceus.ui.res.cancel
import app.sinceus.ui.res.done
import app.sinceus.ui.res.editor_hint
import app.sinceus.ui.res.other_photo
import app.sinceus.ui.res.reset
import app.sinceus.ui.res.your_photo
import coil3.compose.AsyncImage
import kotlin.math.max
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/** Höhe des Titelbilds: 60 % des Bildschirms, damit Hochformat-Fotos gut passen. */
@Composable
fun heroHeight(): Dp = with(LocalDensity.current) {
    (LocalWindowInfo.current.containerSize.height * 0.6f).toDp()
}

/** Euer Foto (mit gespeichertem Ausschnitt) oder das gewählte Standardmotiv. */
@Composable
fun CouplePhoto(
    settings: LoveSettings,
    modifier: Modifier = Modifier,
    /** Ausschnitt, null = der gespeicherte */
    focusX: Float? = null,
    focusY: Float? = null,
    zoom: Float? = null,
    onImageSize: (Size) -> Unit = {},
) {
    // Bei mehreren Beziehungen kann jede ihr eigenes Foto haben (Issue #124)
    val shown = settings.shownPhotos()
    val fx = focusX ?: shown.focusX
    val fy = focusY ?: shown.focusY
    val z = zoom ?: shown.zoom
    val path = shown.photoPath
    Box(modifier.clipToBounds()) {
        if (path != null) {
            AsyncImage(
                model = path,
                contentDescription = stringResource(Res.string.your_photo),
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(fx, fy),
                onSuccess = { onImageSize(it.painter.intrinsicSize) },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = z
                        scaleY = z
                        transformOrigin = TransformOrigin((fx + 1) / 2, (fy + 1) / 2)
                    },
            )
        } else {
            PresetBackground(Presets.getOrElse(shown.presetIndex) { Presets[0] }, Modifier.fillMaxSize())
        }
    }
}

/** Pause zwischen zwei Fotos der Diashow */
private const val SLIDE_MS = 6_000L

/**
 * Titelbild: euer Foto (oder Motiv) und, falls gewählt, die weiteren Fotos der Diashow
 * im sanften Wechsel. Ohne weitere Fotos steht einfach euer Foto da.
 */
@Composable
fun HeroPhoto(all: LoveSettings, modifier: Modifier = Modifier) {
    // Eigenes Foto der gezeigten Beziehung, bei „Alle“ die Fotos aller in der Diashow (Issue #124)
    val settings = all.shownPhotos()
    val slides = settings.slides
    val count = 1 + slides.size
    var index by remember(slides) { mutableIntStateOf(0) }
    // Im Hintergrund pausiert die Diashow
    val visible = appVisible()
    if (count > 1 && visible) {
        LaunchedEffect(slides) {
            while (true) {
                delay(SLIDE_MS)
                index = (index + 1) % count
            }
        }
    }
    Crossfade(
        targetState = index,
        animationSpec = tween(1200),
        label = "slideshow",
        modifier = modifier.clipToBounds(),
    ) { i ->
        // Während des Überblendens kann die Liste schon kürzer geworden sein
        val slide = slides.getOrNull(i - 1)
        if (slide == null) {
            CouplePhoto(settings, Modifier.fillMaxSize())
        } else {
            AsyncImage(
                model = slide,
                contentDescription = stringResource(Res.string.your_photo),
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0f, DEFAULT_FOCUS_Y),
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun PresetBackground(preset: Preset, modifier: Modifier = Modifier) {
    Box(modifier.background(preset.brush)) {
        Icon(
            Icons.Rounded.Favorite,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.10f),
            modifier = Modifier
                .align(Alignment.Center)
                .size(220.dp),
        )
    }
}

/** Verlauf, damit Schrift auf jedem Foto lesbar bleibt */
val PhotoScrim = Brush.verticalGradient(
    0f to Color.Black.copy(alpha = 0.35f),
    0.2f to Color.Transparent,
    0.6f to Color.Transparent,
    1f to Color.Black.copy(alpha = 0.7f),
)

/**
 * Bildausschnitt anpassen: zeigt das Titelbild in Originalgröße, verschieben
 * mit einem Finger, zoomen mit zwei Fingern.
 */
@Composable
fun PhotoEditorScreen(
    settings: LoveSettings,
    onPickOther: () -> Unit,
    onCancel: () -> Unit,
    onSave: (Float, Float, Float) -> Unit,
) {
    var fx by remember(settings.photoPath) { mutableFloatStateOf(settings.focusX) }
    var fy by remember(settings.photoPath) { mutableFloatStateOf(settings.focusY) }
    var zoom by remember(settings.photoPath) { mutableFloatStateOf(settings.zoom) }
    var frame by remember { mutableStateOf(IntSize.Zero) }
    var image by remember { mutableStateOf(Size.Unspecified) }
    val backPreview = rememberBackPreview(onBack = onCancel)

    Column(
        Modifier
            .fillMaxSize()
            .backPreview(backPreview)
            .background(Color.Black),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(heroHeight())
                .onSizeChanged { frame = it }
                .pointerInput(settings.photoPath) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        zoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                        if (image.isSpecified() && frame != IntSize.Zero) {
                            // Wie weit ragt das (gezoomte) Bild über den Rahmen hinaus?
                            val base = max(frame.width / image.width, frame.height / image.height)
                            val overX = image.width * base * zoom - frame.width
                            val overY = image.height * base * zoom - frame.height
                            if (overX > 1f) fx = (fx - 2 * pan.x / overX).coerceIn(-1f, 1f)
                            if (overY > 1f) fy = (fy - 2 * pan.y / overY).coerceIn(-1f, 1f)
                        }
                    }
                },
        ) {
            CouplePhoto(settings, Modifier.fillMaxSize(), fx, fy, zoom, onImageSize = { image = it })
            Box(
                Modifier
                    .fillMaxSize()
                    .background(PhotoScrim),
            )
            NamesOverlay(settings, Modifier.align(Alignment.BottomStart))
        }

        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.OpenWith, null, tint = Color.White.copy(alpha = 0.8f))
                Text(
                    stringResource(Res.string.adjust_crop),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    stringResource(Res.string.editor_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onPickOther) { Text(stringResource(Res.string.other_photo), color = Color.White) }
                    OutlinedButton(onClick = {
                        fx = 0f
                        fy = DEFAULT_FOCUS_Y
                        zoom = 1f
                    }) { Text(stringResource(Res.string.reset), color = Color.White) }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TextButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                        Text(stringResource(Res.string.cancel), color = Color.White)
                    }
                    Button(onClick = { onSave(fx, fy, zoom) }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(Res.string.done))
                    }
                }
            }
        }
    }
}

private fun Size.isSpecified() = this != Size.Unspecified && width > 0f && height > 0f
