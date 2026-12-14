package dev.cyrzan.skeleton.core.sdui.impl.monitoring

import dev.cyrzan.skeleton.core.sdui.impl.actions.ActionIssue
import dev.cyrzan.skeleton.core.sdui.impl.contract.ParseIssue
import dev.cyrzan.skeleton.core.sdui.impl.data.remote.FailureReason
import dev.cyrzan.skeleton.core.sdui.impl.ui.mapper.MapperIssue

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
