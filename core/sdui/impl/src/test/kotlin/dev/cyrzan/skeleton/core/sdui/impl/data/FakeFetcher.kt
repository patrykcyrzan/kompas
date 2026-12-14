package dev.cyrzan.skeleton.core.sdui.impl.data

import dev.cyrzan.skeleton.core.sdui.impl.Fixtures
import dev.cyrzan.skeleton.core.sdui.impl.data.contract.ParseResult
import dev.cyrzan.skeleton.core.sdui.impl.data.contract.SduiParser
import dev.cyrzan.skeleton.core.sdui.impl.data.remote.PlacementsFetcher
import dev.cyrzan.skeleton.core.sdui.impl.data.remote.RemoteResult
import dev.cyrzan.skeleton.core.sdui.impl.domain.FailureReason

/** Answers with a fixture (or [failure]); counts the requests. */
internal class FakeFetcher(var fixture: String = "valid") : PlacementsFetcher {
    var failure: FailureReason? = null
    var calls = 0
    var onFetch: suspend () -> Unit = {}

    override suspend fun fetch(placementIds: List<String>): RemoteResult {
        calls++
        onFetch()
        failure?.let { return RemoteResult.Failure(it) }
        return RemoteResult.Success(SduiParser.parsePlacements(Fixtures.read(fixture)) as ParseResult.Success)
    }
}
