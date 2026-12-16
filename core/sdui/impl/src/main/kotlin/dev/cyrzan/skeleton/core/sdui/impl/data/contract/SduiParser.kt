package dev.cyrzan.skeleton.core.sdui.impl.data.contract

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

/**
 * Reads a placements response with errors isolated as tightly as possible: a broken placement, section
 * or tile is dropped alone, everything else is shown. Unknown component types are skipped, unknown
 * actions kept as [ActionDto.Unknown] (the mapper hides what would trigger them).
 *
 * This file reads the envelope; sections are read by [SectionParser], actions by [ActionParser].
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
            sections.take(MAX_SECTIONS).mapIndexedNotNull { index, section -> SectionParser.parse(placementId, index, section, issues) }
        }
        return ParseResult.Success(experiments = analytics.experiments, placements = parsed, issues = issues)
    }
}
