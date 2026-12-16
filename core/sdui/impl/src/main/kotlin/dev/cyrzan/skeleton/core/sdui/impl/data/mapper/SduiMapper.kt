package dev.cyrzan.skeleton.core.sdui.impl.data.mapper

import dev.cyrzan.skeleton.core.sdui.impl.data.contract.BannerStyleDto
import dev.cyrzan.skeleton.core.sdui.impl.data.contract.HeroBannerDataDto
import dev.cyrzan.skeleton.core.sdui.impl.data.contract.ImageDto
import dev.cyrzan.skeleton.core.sdui.impl.data.contract.ImageRatioDto
import dev.cyrzan.skeleton.core.sdui.impl.data.contract.InfoCardDataDto
import dev.cyrzan.skeleton.core.sdui.impl.data.contract.SectionDto
import dev.cyrzan.skeleton.core.sdui.impl.data.contract.SeverityDto
import dev.cyrzan.skeleton.core.sdui.impl.data.contract.ShortcutRowDataDto
import dev.cyrzan.skeleton.core.sdui.impl.domain.Placement
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.BannerStyle
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.HeroBanner
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.ImageRatio
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.InfoCard
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.Section
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.SectionAnalytics
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.SectionImage
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.Severity
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.Shortcut
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.ShortcutRow
import java.net.URI
import java.net.URISyntaxException

/** Why a section or a part of it was not shown – for monitoring. */
internal sealed interface MapperIssue {
    data class DroppedSection(val placementId: String, val type: String, val reason: String) : MapperIssue
    data class DroppedItem(val placementId: String, val sectionId: String, val reason: String) : MapperIssue
    data class DroppedImage(val placementId: String, val sectionId: String) : MapperIssue
    data class DeadCta(val placementId: String, val sectionId: String) : MapperIssue
}

internal class MappedPlacements(
    val placements: Map<String, Placement>,
    val issues: List<MapperIssue>,
)

/**
 * DTO -> domain: the only way contract data reaches the rest of the engine.
 *
 * Semantic validation on top of the parser: what is valid JSON but must not reach the screen.
 * - required texts blank -> the section is dropped,
 * - an id that is malformed or repeated in its placement -> dropped (lazy list keys must be unique),
 * - no runnable action -> no CTA, not clickable; a tile without one is dropped,
 * - images only over https from the allowed hosts, otherwise without the image.
 */
internal class SduiMapper(
    imageHosts: Set<String>,
    private val actionMapper: ActionMapper = ActionMapper(),
) {

    private val imageHosts = imageHosts.map { it.lowercase() }

    /**
     * @param sections parsed sections per placement.
     * @param experiments of the response the placements came from.
     */
    fun map(sections: Map<String, List<SectionDto>>, experiments: List<String>): MappedPlacements {
        val issues = mutableListOf<MapperIssue>()
        val placements = sections.mapValues { (placementId, dtos) ->
            val seenIds = mutableSetOf<String>()
            val mapped = dtos.mapNotNull { section ->
                val analytics = SectionAnalytics(
                    placementId = placementId,
                    componentType = section.type,
                    impressionId = section.analytics.impressionId?.takeIf { it.isNotBlank() },
                    experiments = experiments,
                )
                val reason = when {
                    !section.id.matches(ID) -> "malformed id"
                    !seenIds.add(section.id) -> "duplicate id"
                    else -> null
                }
                if (reason != null) {
                    issues += MapperIssue.DroppedSection(placementId, section.type, reason)
                    null
                } else {
                    mapSection(section, analytics, issues)
                }
            }
            Placement(sections = mapped, experiments = experiments)
        }
        return MappedPlacements(placements, issues)
    }

    private fun mapSection(section: SectionDto, analytics: SectionAnalytics, issues: MutableList<MapperIssue>): Section? {
        val placementId = analytics.placementId
        fun drop(reason: String): Section? {
            issues += MapperIssue.DroppedSection(placementId, section.type, reason)
            return null
        }
        val action = actionMapper.map(section.action)
        return when (val data = section.data) {
            is HeroBannerDataDto -> {
                val title = data.title.clean() ?: return drop("blank title")
                val ctaLabel = data.ctaLabel.clean()
                if (ctaLabel != null && action == null) issues += MapperIssue.DeadCta(placementId, section.id)
                HeroBanner(
                    id = section.id,
                    analytics = analytics,
                    title = title,
                    subtitle = data.subtitle.clean(),
                    image = data.image?.let { image ->
                        mapImage(image).also { if (it == null) issues += MapperIssue.DroppedImage(placementId, section.id) }
                    },
                    style = data.style.toUi(),
                    ctaLabel = ctaLabel?.takeIf { action != null },
                    action = action,
                )
            }
            is InfoCardDataDto -> InfoCard(
                id = section.id,
                analytics = analytics,
                severity = data.severity.toUi(),
                icon = data.icon.clean(),
                title = data.title.clean() ?: return drop("blank title"),
                body = data.body.clean() ?: return drop("blank body"),
                action = action,
            )
            is ShortcutRowDataDto -> {
                val seenIds = mutableSetOf<String>()
                val items = data.items.mapNotNull { item ->
                    val itemAction = actionMapper.map(item.action)
                    val label = item.label.clean()
                    val reason = when {
                        !item.id.matches(ID) -> "malformed id"
                        !seenIds.add(item.id) -> "duplicate id"
                        label == null -> "blank label"
                        itemAction == null -> "no runnable action"
                        else -> null
                    }
                    if (reason != null) {
                        issues += MapperIssue.DroppedItem(placementId, section.id, reason)
                        return@mapNotNull null
                    }
                    Shortcut(
                        id = item.id,
                        label = label!!,
                        icon = item.icon.clean(),
                        badgeText = item.badgeText.clean(),
                        action = itemAction!!,
                    )
                }
                if (items.isEmpty()) return drop("no items")
                ShortcutRow(id = section.id, analytics = analytics, items = items)
            }
        }
    }

    private fun mapImage(image: ImageDto): SectionImage? {
        val url = image.url.takeIf(::isAllowedImageUrl) ?: return null
        return SectionImage(
            url = url,
            darkUrl = image.darkUrl?.takeIf(::isAllowedImageUrl),
            ratio = image.ratio.toUi(),
            decorative = image.decorative,
            contentDescription = image.contentDescription.clean(),
        )
    }

    /** https and a host on the list (or its subdomain) – compared on the parsed host, never with startsWith. */
    private fun isAllowedImageUrl(url: String): Boolean {
        val uri = try {
            URI(url)
        } catch (e: URISyntaxException) {
            return false
        }
        if (uri.scheme?.lowercase() != "https" || uri.userInfo != null) return false
        val host = uri.host?.lowercase()?.trimEnd('.') ?: return false
        return imageHosts.any { host == it || host.endsWith(".$it") }
    }

    private fun String?.clean(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

    private fun BannerStyleDto.toUi() = when (this) {
        BannerStyleDto.Primary -> BannerStyle.Primary
        BannerStyleDto.Surface -> BannerStyle.Surface
        BannerStyleDto.Accent -> BannerStyle.Accent
        BannerStyleDto.Warning -> BannerStyle.Warning
    }

    private fun SeverityDto.toUi() = when (this) {
        SeverityDto.Info -> Severity.Info
        SeverityDto.Warning -> Severity.Warning
        SeverityDto.Success -> Severity.Success
    }

    private fun ImageRatioDto.toUi() = when (this) {
        ImageRatioDto.Wide16x9 -> ImageRatio.Wide16x9
        ImageRatioDto.Banner3x1 -> ImageRatio.Banner3x1
        ImageRatioDto.Square1x1 -> ImageRatio.Square1x1
    }

    private companion object {
        val ID = Regex("[A-Za-z0-9_-]{1,64}")
    }
}
