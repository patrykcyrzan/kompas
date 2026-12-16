package dev.cyrzan.skeleton.core.sdui.impl.monitoring

import dev.cyrzan.skeleton.core.sdui.impl.data.contract.ParseIssue
import dev.cyrzan.skeleton.core.sdui.impl.data.mapper.MapperIssue
import dev.cyrzan.skeleton.core.sdui.impl.domain.FailureReason
import dev.cyrzan.skeleton.core.sdui.impl.ui.action.ActionIssue

/** Health of the SDUI engine: what failed, what was dropped, how fast slots appear. */
internal interface SduiMonitor {

    /** First content of a host screen, [durationMs] after its controller was created (time to first content). */
    fun onFirstContent(durationMs: Long, fromCache: Boolean)

    fun onFetchFailed(reason: FailureReason)

    fun onParseIssues(issues: List<ParseIssue>)

    fun onMapperIssues(issues: List<MapperIssue>)

    fun onActionIssue(issue: ActionIssue)

    fun onImageError()

    object None : SduiMonitor {
        override fun onFirstContent(durationMs: Long, fromCache: Boolean) = Unit
        override fun onFetchFailed(reason: FailureReason) = Unit
        override fun onParseIssues(issues: List<ParseIssue>) = Unit
        override fun onMapperIssues(issues: List<MapperIssue>) = Unit
        override fun onActionIssue(issue: ActionIssue) = Unit
        override fun onImageError() = Unit
    }
}
