package dev.cyrzan.skeleton.core.sdui.impl.data.contract

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull

/** Highest `schemaVersion` (the envelope) this app understands. A higher one = incompatible response. */
internal const val SUPPORTED_SCHEMA_VERSION = 1

/** Max sections per placement; the rest is cut off. */
internal const val MAX_SECTIONS = 50

/** Max elements of a collection inside a section (e.g. shortcut tiles); the rest is cut off. */
internal const val MAX_ITEMS = 30

/** Separate from the app's Json: SDUI needs `coerceInputValues` (unknown enum -> default). */
internal val SduiJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    explicitNulls = false
}

internal sealed interface ParseResult {

    data class Success(
        val experiments: List<String>,
        /** Only the placements that were in the response, each with the sections that could be read. */
        val placements: Map<String, List<SectionDto>>,
        val issues: List<ParseIssue>,
    ) : ParseResult

    /** Nothing can be shown from this response. */
    data class Failure(val issue: ParseIssue) : ParseResult
}

/** What went wrong while reading – for monitoring. Never contains texts or URLs from the response. */
internal sealed interface ParseIssue {
    data class Malformed(val reason: String) : ParseIssue
    data class IncompatibleSchema(val version: Int) : ParseIssue
    data class MalformedPlacement(val placementId: String) : ParseIssue
    data class MalformedSection(val placementId: String, val index: Int, val type: String?) : ParseIssue
    data class MalformedItem(val placementId: String, val sectionId: String, val index: Int) : ParseIssue
    data class UnknownComponent(val placementId: String, val type: String) : ParseIssue
    data class UnknownAction(val type: String?) : ParseIssue
    data class Truncated(val placementId: String, val what: String, val dropped: Int) : ParseIssue
}

/**
 * Reads a placements response with errors isolated as tightly as possible: a broken placement, section
 * or tile is dropped alone, everything else is shown. Unknown component types are skipped, unknown
 * actions kept as [ActionDto.Unknown] (the mapper hides what would trigger them).
 */
internal object SduiParser {

    fun parsePlacements(body: String): ParseResult {
        val root = try {
            SduiJson.parseToJsonElement(body) as? JsonObject
        } catch (e: SerializationException) {
            null
        } ?: return ParseResult.Failure(ParseIssue.Malformed("Not a JSON object"))

        val version = (root["schemaVersion"] as? JsonPrimitive)?.intOrNull
            ?: return ParseResult.Failure(ParseIssue.Malformed("No schemaVersion"))
        if (version > SUPPORTED_SCHEMA_VERSION) return ParseResult.Failure(ParseIssue.IncompatibleSchema(version))

        val placements = root["placements"] as? JsonObject
            ?: return ParseResult.Failure(ParseIssue.Malformed("No placements"))

        val issues = mutableListOf<ParseIssue>()
        val analytics = root["analytics"]?.let { decodeOrNull<ScreenAnalyticsDto>(it) } ?: ScreenAnalyticsDto()

        val parsed = placements.mapValues { (placementId, element) ->
            val sections = element as? JsonArray
            if (sections == null) {
                issues += ParseIssue.MalformedPlacement(placementId)
                return@mapValues emptyList()
            }
            if (sections.size > MAX_SECTIONS) issues += ParseIssue.Truncated(placementId, "sections", sections.size - MAX_SECTIONS)
            sections.take(MAX_SECTIONS).mapIndexedNotNull { index, section -> parseSection(placementId, index, section, issues) }
        }
        return ParseResult.Success(experiments = analytics.experiments, placements = parsed, issues = issues)
    }

    private fun parseSection(placementId: String, index: Int, element: JsonElement, issues: MutableList<ParseIssue>): SectionDto? {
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
        val dataElement = section["data"]
        val data = try {
            when (componentType) {
                ComponentType.HeroBanner -> SduiJson.decodeFromJsonElement<HeroBannerDataDto>(dataElement.requireObject())
                ComponentType.InfoCard -> SduiJson.decodeFromJsonElement<InfoCardDataDto>(dataElement.requireObject())
                ComponentType.ShortcutRow -> parseShortcutRow(placementId, id, dataElement.requireObject(), issues)
            }
        } catch (e: IllegalArgumentException) {
            // SerializationException is an IllegalArgumentException, and so is requireObject()'s.
            issues += ParseIssue.MalformedSection(placementId, index, type)
            return null
        }
        return SectionDto(
            id = id,
            type = type,
            analytics = section["analytics"]?.let { decodeOrNull<SectionAnalyticsDto>(it) } ?: SectionAnalyticsDto(),
            action = section["action"]?.let { parseAction(it, issues) },
            data = data,
        )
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
                action = (element as JsonObject)["action"]?.let { parseAction(it, issues) },
            )
        }
        return ShortcutRowDataDto(parsed)
    }

    /** Never fails: anything it cannot read becomes [ActionDto.Unknown]. */
    fun parseAction(element: JsonElement, issues: MutableList<ParseIssue>): ActionDto {
        val action = element as? JsonObject
            ?: return ActionDto.Unknown(null).also { issues += ParseIssue.UnknownAction(null) }
        val type = action.string("type")
        val parsed = when (ActionType.fromWire(type)) {
            ActionType.Navigate -> action.string("deeplink")?.let(ActionDto::Navigate)
            ActionType.OpenWebView -> action.string("url")?.let { ActionDto.OpenWebView(url = it, title = action.string("title")) }
            ActionType.OpenExternal -> action.string("url")?.let(ActionDto::OpenExternal)
            ActionType.TrackEvent -> action.string("name")?.let { name ->
                val params = (action["params"] as? JsonObject).orEmpty()
                    .mapNotNull { (key, value) -> (value as? JsonPrimitive)?.contentOrNull?.let { key to it } }
                    .toMap()
                ActionDto.TrackEvent(name, params)
            }
            ActionType.Composite -> (action["actions"] as? JsonArray)?.let { list ->
                ActionDto.Composite(list.map { parseAction(it, issues) })
            }
            null -> null
        }
        return parsed ?: ActionDto.Unknown(type).also { issues += ParseIssue.UnknownAction(type) }
    }

    private inline fun <reified T> decodeOrNull(element: JsonElement): T? = try {
        SduiJson.decodeFromJsonElement<T>(element)
    } catch (e: IllegalArgumentException) {
        null
    }

    private fun JsonElement?.requireObject(): JsonObject = requireNotNull(this as? JsonObject) { "data is not an object" }

    private fun JsonObject.string(key: String): String? =
        (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull
}
