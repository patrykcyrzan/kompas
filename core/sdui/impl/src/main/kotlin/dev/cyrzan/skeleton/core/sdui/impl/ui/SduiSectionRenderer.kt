package dev.cyrzan.skeleton.core.sdui.impl.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.cyrzan.skeleton.core.designsystem.component.DsBannerStyle
import dev.cyrzan.skeleton.core.designsystem.component.DsHeroBanner
import dev.cyrzan.skeleton.core.designsystem.component.DsIcons
import dev.cyrzan.skeleton.core.designsystem.component.DsImageRatio
import dev.cyrzan.skeleton.core.designsystem.component.DsInfoCard
import dev.cyrzan.skeleton.core.designsystem.component.DsSeverity
import dev.cyrzan.skeleton.core.designsystem.component.DsShortcut
import dev.cyrzan.skeleton.core.designsystem.component.DsShortcutRow
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.BannerStyle
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.HeroBanner
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.ImageRatio
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.InfoCard
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.SduiAction
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.Section
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.SectionImage
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.Severity
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.ShortcutRow

/** Content wider than this is centered – on tablets and unfolded foldables a banner must not stretch edge to edge. */
private val MAX_CONTENT_WIDTH = 600.dp

/**
 * Draws one section with a design system component. Exhaustive `when`: a new [Section] does not
 * compile until it has a component.
 *
 * @param onAction a tap on something with an action; the item id when it was a tile of a row.
 */
@Composable
internal fun SduiSectionRenderer(
    section: Section,
    onAction: (SduiAction, itemId: String?) -> Unit,
    modifier: Modifier = Modifier,
    onImageError: () -> Unit = {},
) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        val content = Modifier.widthIn(max = MAX_CONTENT_WIDTH).fillMaxWidth()
        when (section) {
            is HeroBanner -> HeroBannerSection(section, onAction, onImageError, content.padding(horizontal = 16.dp, vertical = 8.dp))
            is InfoCard -> InfoCardSection(section, onAction, content.padding(horizontal = 16.dp, vertical = 8.dp))
            is ShortcutRow -> ShortcutRowSection(section, onAction, content.padding(vertical = 8.dp))
        }
    }
}

@Composable
private fun HeroBannerSection(
    section: HeroBanner,
    onAction: (SduiAction, itemId: String?) -> Unit,
    onImageError: () -> Unit,
    modifier: Modifier,
) {
    val action = section.action
    DsHeroBanner(
        title = section.title,
        subtitle = section.subtitle,
        style = section.style.toDs(),
        imageRatio = section.image?.ratio?.toDs() ?: DsImageRatio.Wide16x9,
        image = section.image?.let { image -> { imageModifier -> SduiImage(image, onImageError, imageModifier) } },
        ctaLabel = section.ctaLabel,
        onClick = action?.let { { onAction(it, null) } },
        modifier = modifier,
    )
}

@Composable
private fun InfoCardSection(section: InfoCard, onAction: (SduiAction, itemId: String?) -> Unit, modifier: Modifier) {
    val action = section.action
    DsInfoCard(
        title = section.title,
        body = section.body,
        severity = section.severity.toDs(),
        icon = DsIcons.named(section.icon),
        onClick = action?.let { { onAction(it, null) } },
        modifier = modifier,
    )
}

@Composable
private fun ShortcutRowSection(section: ShortcutRow, onAction: (SduiAction, itemId: String?) -> Unit, modifier: Modifier) {
    DsShortcutRow(
        items = section.items.map { item ->
            DsShortcut(
                key = item.id,
                label = item.label,
                icon = DsIcons.named(item.icon),
                badgeText = item.badgeText,
                onClick = { onAction(item.action, item.id) },
            )
        },
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = modifier,
    )
}

/**
 * Crop to the design system's ratio. While loading and after a failure the surface color stays –
 * the banner's texts and CTA keep working without the picture.
 */
@Composable
private fun SduiImage(image: SectionImage, onError: () -> Unit, modifier: Modifier) {
    val placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceVariant)
    // The app's theme, not isSystemInDarkTheme(): the app may override the system setting.
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    AsyncImage(
        model = image.urlFor(darkTheme),
        contentDescription = if (image.decorative) null else image.contentDescription,
        contentScale = ContentScale.Crop,
        placeholder = placeholder,
        error = placeholder,
        onError = { onError() },
        modifier = modifier,
    )
}

private fun BannerStyle.toDs() = when (this) {
    BannerStyle.Primary -> DsBannerStyle.Primary
    BannerStyle.Surface -> DsBannerStyle.Surface
    BannerStyle.Accent -> DsBannerStyle.Accent
    BannerStyle.Warning -> DsBannerStyle.Warning
}

private fun Severity.toDs() = when (this) {
    Severity.Info -> DsSeverity.Info
    Severity.Warning -> DsSeverity.Warning
    Severity.Success -> DsSeverity.Success
}

private fun ImageRatio.toDs() = when (this) {
    ImageRatio.Wide16x9 -> DsImageRatio.Wide16x9
    ImageRatio.Banner3x1 -> DsImageRatio.Banner3x1
    ImageRatio.Square1x1 -> DsImageRatio.Square1x1
}
