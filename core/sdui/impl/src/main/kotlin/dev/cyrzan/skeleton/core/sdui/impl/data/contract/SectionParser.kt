package dev.cyrzan.skeleton.core.sdui.impl.data.contract

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Reads one section: the common envelope (id, type, analytics, action) and the `data` of its type.
 * A broken section is dropped alone; inside a [ComponentType.ShortcutRow] a broken tile is dropped alone.
 */
internal object SectionParser {

    /** `null` when the section cannot be shown (malformed or of an unknown type) – reported in [issues]. */
    fun parse(placementId: String, index: Int, element: JsonElement, issues: MutableList<ParseIssue>): SectionDto? {
        val section = element as? JsonObject
        val type = section?.string("type")
        val id = section?.string("id")
        if (section == null || type == null || id == null) {
            issues += ParseIssue.MalformedSection(placementId, index, type)
            return null
        }
        val componentType = ComponentType.fromWire(type)
        if (componentType == null) {
            issues += ParseIssue.UnknownComponent(placementId, type)
            return null
        }
        val data = try {
            parseData(componentType, section["data"], placementId, id, issues)
        } catch (e: IllegalArgumentException) {
            // SerializationException is an IllegalArgumentException, and so are the "not an object" checks.
            issues += ParseIssue.MalformedSection(placementId, index, type)
            return null
        }
        return SectionDto(
            id = id,
            type = type,
            analytics = section["analytics"]?.let { decodeOrNull<SectionAnalyticsDto>(it) } ?: SectionAnalyticsDto(),
            action = section["action"]?.let { ActionParser.parse(it, issues) },
            data = data,
        )
    }

    /** Throws [IllegalArgumentException] when `data` does not fit [type] – the section is dropped then. */
    private fun parseData(
        type: ComponentType,
        data: JsonElement?,
        placementId: String,
        sectionId: String,
        issues: MutableList<ParseIssue>,
    ): ComponentDataDto = when (type) {
        ComponentType.HeroBanner -> decodeObject<HeroBannerDataDto>(data)
        ComponentType.InfoCard -> decodeObject<InfoCardDataDto>(data)
        ComponentType.ShortcutRow -> parseShortcutRow(placementId, sectionId, requireNotNull(data as? JsonObject) { "not an object" }, issues)
    }

    private fun parseShortcutRow(
        placementId: String,
        sectionId: String,
        data: JsonObject,
        issues: MutableList<ParseIssue>,
    ): ShortcutRowDataDto {
        val items = requireNotNull(data["items"] as? JsonArray) { "items is not a list" }
        if (items.size > MAX_ITEMS) issues += ParseIssue.Truncated(placementId, "items of $sectionId", items.size - MAX_ITEMS)
        val parsed = items.take(MAX_ITEMS).mapIndexedNotNull { index, element ->
            val fields = decodeOrNull<ShortcutItemFieldsDto>(element)
            if (fields == null) {
                issues += ParseIssue.MalformedItem(placementId, sectionId, index)
                return@mapIndexedNotNull null
            }
            ShortcutItemDto(
                id = fields.id,
                label = fields.label,
                icon = fields.icon,
                badgeText = fields.badgeText,
                action = (element as JsonObject)["action"]?.let { ActionParser.parse(it, issues) },
            )
        }
        return ShortcutRowDataDto(parsed)
    }
}
