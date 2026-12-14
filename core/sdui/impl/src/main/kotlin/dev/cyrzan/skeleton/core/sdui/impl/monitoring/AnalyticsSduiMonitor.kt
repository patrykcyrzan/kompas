package dev.cyrzan.skeleton.core.sdui.impl.monitoring

import dev.cyrzan.skeleton.core.analytics.Analytics
import dev.cyrzan.skeleton.core.analytics.AnalyticsEvent
import dev.cyrzan.skeleton.core.analytics.anonymous
import dev.cyrzan.skeleton.core.sdui.impl.data.contract.ParseIssue
import dev.cyrzan.skeleton.core.sdui.impl.data.mapper.MapperIssue
import dev.cyrzan.skeleton.core.sdui.impl.domain.FailureReason
import dev.cyrzan.skeleton.core.sdui.impl.ui.action.ActionIssue

/**
 * Reports SDUI health through the consent-free tier of analytics (counts only, nothing about the user)
 * and the log. The project has no crash reporter yet; when one comes, [log] is where non-fatals go.
 *
 * - `sdui_health` – one problem: `kind`, `detail` (a type name or reason code, never content), `app_version`.
 *   Problems in content (parse, mapping) are reported once per process: a broken section on a screen the
 *   user visits ten times is one problem, not ten. Fetch failures are reported every time – they are a rate.
 * - `sdui_ttfc` – time to first content of a host screen and whether it came from the cache.
 *
 * Together they give per app version: error rate (health / ttfc), unknown types, cache hit ratio, TTFC.
 *
 * @param imageErrorSampling share of image errors reported (0..1) – a CDN outage must not flood analytics.
 */
internal class AnalyticsSduiMonitor(
    private val analytics: Analytics,
    private val appVersion: String,
    private val log: (String) -> Unit,
    private val imageErrorSampling: Double = 0.1,
    private val random: () -> Double = Math::random,
) : SduiMonitor {

    private val reported = mutableSetOf<String>()

    override fun onFirstContent(durationMs: Long, fromCache: Boolean) {
        analytics.track(
            AnalyticsEvent(
                TTFC,
                listOf(
                    anonymous("duration_ms", durationMs),
                    anonymous("from_cache", fromCache),
                    anonymous("app_version", appVersion),
                ),
            ),
        )
    }

    override fun onFetchFailed(reason: FailureReason) {
        val (kind, detail) = when (reason) {
            FailureReason.Timeout -> "fetch_timeout" to null
            FailureReason.Network -> "fetch_network" to null
            FailureReason.Unauthorized -> "fetch_unauthorized" to null
            is FailureReason.Http -> "fetch_http" to reason.code.toString()
            FailureReason.TooLarge -> "response_too_large" to null
            // The whole response unusable: reported like the same parse problems, once per process.
            is FailureReason.Malformed -> return report("parse_malformed_response", reason.reason, signature = reason)
            is FailureReason.IncompatibleSchema ->
                return report("parse_incompatible_schema", reason.version.toString(), signature = reason)
        }
        report(kind, detail, once = false)
    }

    override fun onParseIssues(issues: List<ParseIssue>) = issues.forEach { issue ->
        when (issue) {
            is ParseIssue.Malformed -> report("parse_malformed_response", issue.reason, signature = issue)
            is ParseIssue.IncompatibleSchema -> report("parse_incompatible_schema", issue.version.toString(), signature = issue)
            is ParseIssue.MalformedPlacement -> report("parse_malformed_placement", null, issue.placementId, issue)
            is ParseIssue.MalformedSection -> report("parse_malformed_section", issue.type, issue.placementId, issue)
            is ParseIssue.MalformedItem -> report("parse_malformed_item", null, issue.placementId, issue)
            is ParseIssue.UnknownComponent -> report("unknown_component", issue.type, issue.placementId, issue)
            is ParseIssue.UnknownAction -> report("unknown_action", issue.type, signature = issue)
            is ParseIssue.Truncated -> report("truncated", issue.what.substringBefore(' '), issue.placementId, issue)
        }
    }

    override fun onMapperIssues(issues: List<MapperIssue>) = issues.forEach { issue ->
        when (issue) {
            is MapperIssue.DroppedSection -> report("dropped_section", issue.reason, issue.placementId, issue)
            is MapperIssue.DroppedItem -> report("dropped_item", issue.reason, issue.placementId, issue)
            is MapperIssue.DroppedImage -> report("dropped_image", null, issue.placementId, issue)
            is MapperIssue.DeadCta -> report("dead_cta", null, issue.placementId, issue)
        }
    }

    override fun onActionIssue(issue: ActionIssue) {
        val kind = when (issue) {
            ActionIssue.LinkUnsupported -> "action_link_unsupported"
            ActionIssue.LinkBlocked -> "action_link_blocked"
            ActionIssue.ExternalFailed -> "action_external_failed"
        }
        report(kind, null, once = false)
    }

    override fun onImageError() {
        if (random() < imageErrorSampling) report("image_error", null, once = false)
    }

    private fun report(kind: String, detail: String?, placementId: String? = null, signature: Any? = null, once: Boolean = true) {
        if (once && !synchronized(reported) { reported.add("$kind|$signature") }) return
        val safeDetail = detail?.sanitized()
        log("$kind${safeDetail?.let { " ($it)" }.orEmpty()}${placementId?.let { " in $it" }.orEmpty()}")
        analytics.track(
            AnalyticsEvent(
                HEALTH,
                listOfNotNull(
                    anonymous("kind", kind),
                    safeDetail?.let { anonymous("detail", it) },
                    placementId?.sanitized()?.let { anonymous("placement_id", it) },
                    anonymous("app_version", appVersion),
                ),
            ),
        )
    }

    /** Details are type names and codes; anything else the server might put there is cut down to that shape. */
    private fun String.sanitized(): String = filter { it.isLetterOrDigit() || it == '_' || it == '-' || it == ' ' }.take(40)

    companion object {
        const val HEALTH = "sdui_health"
        const val TTFC = "sdui_ttfc"
    }
}
