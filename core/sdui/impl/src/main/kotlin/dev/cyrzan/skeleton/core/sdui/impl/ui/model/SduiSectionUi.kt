package dev.cyrzan.skeleton.core.sdui.impl.ui.model

import androidx.compose.runtime.Immutable
import dev.cyrzan.skeleton.core.sdui.api.SduiBlock
import dev.cyrzan.skeleton.core.sdui.impl.actions.SduiAction

/** A section ready to draw: validated, immutable, every action runnable. */
@Immutable
internal sealed interface SduiSectionUi : SduiBlock {
    val id: String
    val analytics: SectionAnalytics

    override val key: String get() = id
    override val contentType: String get() = analytics.componentType
}

/** Where a section was shown and what the server said about it – for click and impression events. */
@Immutable
internal data class SectionAnalytics(
    val placementId: String,
    val componentType: String,
    /** From the server: pseudonymous, needs consent. */
    val impressionId: String?,
    val experiments: List<String>,
)

@Immutable
internal data class HeroBannerUi(
    override val id: String,
    override val analytics: SectionAnalytics,
    val title: String,
    val subtitle: String?,
    val image: ImageUi?,
    val style: BannerStyle,
    /** Shown only together with an [action]. */
    val ctaLabel: String?,
    /** `null` = the banner is not clickable. */
    val action: SduiAction?,
) : SduiSectionUi

@Immutable
internal data class InfoCardUi(
    override val id: String,
    override val analytics: SectionAnalytics,
    val severity: Severity,
    val icon: String?,
    val title: String,
    val body: String,
    val action: SduiAction?,
) : SduiSectionUi

@Immutable
internal data class ShortcutRowUi(
    override val id: String,
    override val analytics: SectionAnalytics,
    /** Never empty; every item has an action. */
    val items: List<ShortcutUi>,
) : SduiSectionUi

@Immutable
internal data class ShortcutUi(
    val id: String,
    val label: String,
    val icon: String?,
    val badgeText: String?,
    val action: SduiAction,
)

@Immutable
internal data class ImageUi(
    val url: String,
    /** Picked when the *app's* theme is dark (not the system's). */
    val darkUrl: String?,
    val ratio: ImageRatio,
    /** `true` = hidden from accessibility services. */
    val decorative: Boolean,
    val contentDescription: String?,
) {
    fun urlFor(darkTheme: Boolean): String = if (darkTheme) darkUrl ?: url else url
}

internal enum class BannerStyle { Primary, Surface, Accent, Warning }

internal enum class Severity { Info, Warning, Success }

internal enum class ImageRatio { Wide16x9, Banner3x1, Square1x1 }
