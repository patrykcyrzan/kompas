package dev.cyrzan.skeleton.core.sdui.impl.analytics

import dev.cyrzan.skeleton.core.analytics.Analytics
import dev.cyrzan.skeleton.core.analytics.AnalyticsEvent
import dev.cyrzan.skeleton.core.analytics.Param
import dev.cyrzan.skeleton.core.analytics.anonymous
import dev.cyrzan.skeleton.core.analytics.pseudonymous
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.SectionAnalytics
import javax.inject.Inject

/**
 * `sdui_click` and `sdui_impression`. Only what the app itself knows is anonymous (the slot, the component
 * type); everything the server sends – section and item ids, impression ids, experiments – needs consent.
 */
internal class SduiTracker @Inject constructor(
    private val analytics: Analytics,
) {

    fun click(section: SectionAnalytics, sectionId: String, itemId: String? = null) {
        analytics.track(AnalyticsEvent(CLICK, section.params(sectionId) + listOfNotNull(itemId?.let { pseudonymous("item_id", it) })))
    }

    fun impression(section: SectionAnalytics, sectionId: String) {
        analytics.track(AnalyticsEvent(IMPRESSION, section.params(sectionId)))
    }

    private fun SectionAnalytics.params(sectionId: String): List<Param> = listOfNotNull(
        anonymous("placement_id", placementId),
        anonymous("component_type", componentType),
        pseudonymous("section_id", sectionId),
        impressionId?.let { pseudonymous("impression_id", it) },
        experiments.takeIf { it.isNotEmpty() }?.let { pseudonymous("experiments", it.joinToString(",")) },
    )

    companion object {
        const val CLICK = "sdui_click"
        const val IMPRESSION = "sdui_impression"
    }
}

/**
 * Impressions already reported on one host screen – each section counts once per screen session
 * (the controller's life), not on every scroll back into view or refresh.
 */
internal class ImpressionLog {

    private val seen = mutableSetOf<String>()

    /** `true` the first time [key] is seen. */
    @Synchronized
    fun firstTime(key: String): Boolean = seen.add(key)
}
