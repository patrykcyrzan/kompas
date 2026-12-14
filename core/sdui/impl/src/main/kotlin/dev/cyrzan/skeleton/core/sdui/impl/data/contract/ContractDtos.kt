package dev.cyrzan.skeleton.core.sdui.impl.data.contract

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// DTOs of `contract/sdui/placements.schema.json` (X-SDUI-Version 1). Pure Kotlin – no Android here.
// Every enum has a default (`coerceInputValues` maps unknown values to it) and every optional field
// a default, so new values and fields from the backend never break older app versions.

/** One section: the envelope (id, analytics, action) is the same for every type, [data] depends on the type. */
internal data class SectionDto(
    val id: String,
    val type: String,
    val analytics: SectionAnalyticsDto,
    val action: ActionDto?,
    val data: ComponentDataDto,
)

@Serializable
internal data class ScreenAnalyticsDto(
    val experiments: List<String> = emptyList(),
)

@Serializable
internal data class SectionAnalyticsDto(
    val impressionId: String? = null,
)

internal sealed interface ComponentDataDto

@Serializable
internal data class HeroBannerDataDto(
    val title: String,
    /** Plain text. Rich text arrives later as a new optional field (`description`), never by changing this one. */
    val subtitle: String? = null,
    val image: ImageDto? = null,
    val style: BannerStyleDto = BannerStyleDto.Surface,
    val ctaLabel: String? = null,
) : ComponentDataDto

@Serializable
internal data class InfoCardDataDto(
    val severity: SeverityDto = SeverityDto.Info,
    val icon: String? = null,
    val title: String,
    val body: String,
) : ComponentDataDto

/** Items are parsed one by one (see [SduiParser]) – one broken tile must not take the whole row down. */
internal data class ShortcutRowDataDto(
    val items: List<ShortcutItemDto>,
) : ComponentDataDto

internal data class ShortcutItemDto(
    val id: String,
    val label: String,
    val icon: String?,
    val badgeText: String?,
    val action: ActionDto?,
)

@Serializable
internal data class ShortcutItemFieldsDto(
    val id: String,
    val label: String,
    val icon: String? = null,
    val badgeText: String? = null,
)

@Serializable
internal data class ImageDto(
    val url: String,
    val darkUrl: String? = null,
    val ratio: ImageRatioDto = ImageRatioDto.Wide16x9,
    val decorative: Boolean = false,
    val contentDescription: String? = null,
)

@Serializable
internal enum class BannerStyleDto {
    @SerialName("primary") Primary,
    @SerialName("surface") Surface,
    @SerialName("accent") Accent,
    @SerialName("warning") Warning,
}

@Serializable
internal enum class SeverityDto {
    @SerialName("info") Info,
    @SerialName("warning") Warning,
    @SerialName("success") Success,
}

@Serializable
internal enum class ImageRatioDto {
    @SerialName("wide_16_9") Wide16x9,
    @SerialName("banner_3_1") Banner3x1,
    @SerialName("square_1_1") Square1x1,
}

/** Actions as sent. Whether one may run (allowed host, scheme, event name) is decided by the mapper. */
internal sealed interface ActionDto {

    data class Navigate(val deeplink: String) : ActionDto

    data class OpenWebView(val url: String, val title: String?) : ActionDto

    data class OpenExternal(val url: String) : ActionDto

    data class TrackEvent(val name: String, val params: Map<String, String>) : ActionDto

    data class Composite(val actions: List<ActionDto>) : ActionDto

    /** A type this app version does not know, or a known one that could not be read. Never runs. */
    data class Unknown(val type: String?) : ActionDto
}
