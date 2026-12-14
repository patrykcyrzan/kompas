package dev.cyrzan.skeleton.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Semantic color variants of a banner – never raw colors from outside the app. */
enum class DsBannerStyle { Primary, Surface, Accent, Warning }

/** Image proportions the design system allows. */
enum class DsImageRatio(val value: Float) {
    Wide16x9(16f / 9f),
    Banner3x1(3f),
    Square1x1(1f),
}

/**
 * A promotional banner: optional image on top, title, optional subtitle and call to action.
 *
 * Texts are always real text (scale with font size, read by TalkBack, translated) – never baked into the image.
 *
 * @param image draws the picture into the modifier it gets (already sized to [imageRatio]); the caller
 *   chooses the loader. `null` = no image.
 * @param onClick `null` = not clickable. With [ctaLabel] a button is shown, which does the same.
 */
@Composable
fun DsHeroBanner(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    style: DsBannerStyle = DsBannerStyle.Surface,
    imageRatio: DsImageRatio = DsImageRatio.Wide16x9,
    image: (@Composable (Modifier) -> Unit)? = null,
    ctaLabel: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val (container, content) = MaterialTheme.colorScheme.bannerColors(style)
    val colors = CardDefaults.cardColors(containerColor = container, contentColor = content)
    val body: @Composable () -> Unit = {
        Column {
            image?.invoke(Modifier.fillMaxWidth().aspectRatio(imageRatio.value))
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                if (subtitle != null) {
                    Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
                }
                if (ctaLabel != null && onClick != null) {
                    // Inside a clickable card: one action, so TalkBack reads the whole banner as one element.
                    FilledTonalButton(onClick = onClick) { Text(ctaLabel) }
                }
            }
        }
    }
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier, colors = colors, content = { body() })
    } else {
        Card(modifier = modifier, colors = colors, content = { body() })
    }
}

private fun ColorScheme.bannerColors(style: DsBannerStyle): Pair<Color, Color> = when (style) {
    DsBannerStyle.Primary -> primaryContainer to onPrimaryContainer
    DsBannerStyle.Surface -> surfaceContainerHigh to onSurface
    DsBannerStyle.Accent -> tertiaryContainer to onTertiaryContainer
    DsBannerStyle.Warning -> errorContainer to onErrorContainer
}
