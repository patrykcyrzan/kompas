package dev.cyrzan.skeleton.core.sdui.impl.domain.model

/**
 * A section of a placement, as the engine works with it: validated, immutable, every action runnable.
 * Pure Kotlin – how it is drawn is up to ui/.
 */
internal sealed interface Section {
    /** Stable and unique within its placement. */
    val id: String
    val analytics: SectionAnalytics

    /** The component type, e.g. `hero_banner`. */
    val type: String get() = analytics.componentType
}

/** Where a section was shown and what the server said about it – for click and impression events. */
internal data class SectionAnalytics(
    val placementId: String,
    val componentType: String,
    /** From the server: pseudonymous, needs consent. */
    val impressionId: String?,
    val experiments: List<String>,
)

internal data class HeroBanner(
    override val id: String,
    override val analytics: SectionAnalytics,
    val title: String,
    val subtitle: String?,
    val image: SectionImage?,
    val style: BannerStyle,
    /** Shown only together with an [action]. */
    val ctaLabel: String?,
    /** `null` = the banner is not clickable. */
    val action: SduiAction?,
) : Section

internal data class InfoCard(
    override val id: String,
    override val analytics: SectionAnalytics,
    val severity: Severity,
    val icon: String?,
    val title: String,
    val body: String,
    val action: SduiAction?,
) : Section

internal data class ShortcutRow(
    override val id: String,
    override val analytics: SectionAnalytics,
    /** Never empty; every item has an action. */
    val items: List<Shortcut>,
) : Section

internal data class Shortcut(
    val id: String,
    val label: String,
    val icon: String?,
    val badgeText: String?,
    val action: SduiAction,
)

internal data class SectionImage(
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
