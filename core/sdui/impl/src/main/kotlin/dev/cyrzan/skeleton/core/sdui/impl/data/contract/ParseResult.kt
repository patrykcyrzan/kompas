package dev.cyrzan.skeleton.core.sdui.impl.data.contract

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
