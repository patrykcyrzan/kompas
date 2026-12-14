package dev.cyrzan.skeleton.core.sdui.impl.data.remote

import dev.cyrzan.skeleton.core.sdui.impl.contract.ParseIssue
import dev.cyrzan.skeleton.core.sdui.impl.contract.ParseResult
import dev.cyrzan.skeleton.core.sdui.impl.contract.SduiParser
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import okhttp3.ResponseBody
import retrofit2.HttpException
import java.io.IOException
import java.io.InterruptedIOException
import kotlin.coroutines.cancellation.CancellationException

/** Max size of a placements response. Checked on the stream, before the body is read into memory. */
internal const val MAX_RESPONSE_BYTES = 512L * 1024

internal sealed interface RemoteResult {
    data class Success(val response: ParseResult.Success) : RemoteResult
    data class Failure(val reason: FailureReason) : RemoteResult
}

/** Every failure ends the same way for the user – a collapsed slot. The reason is for monitoring only. */
internal sealed interface FailureReason {
    data object Timeout : FailureReason
    data object Network : FailureReason

    /** 401: a silent collapse. Never sign the user out or open login because of a slot. */
    data object Unauthorized : FailureReason
    data class Http(val code: Int) : FailureReason
    data object TooLarge : FailureReason
    data class Unreadable(val issue: ParseIssue) : FailureReason
}

/** One request for the given placements. Never throws (except cancellation). */
internal fun interface PlacementsFetcher {
    suspend fun fetch(placementIds: List<String>): RemoteResult
}

internal class SduiRemoteDataSource(
    private val service: SduiService,
    /** Parsing and mapping never run on the main thread. */
    private val parsingDispatcher: CoroutineDispatcher,
) : PlacementsFetcher {

    override suspend fun fetch(placementIds: List<String>): RemoteResult = try {
        val body = service.placements(placementIds.joinToString(","))
        val text = withContext(parsingDispatcher) { body.readLimited() }
        if (text == null) {
            RemoteResult.Failure(FailureReason.TooLarge)
        } else {
            when (val parsed = withContext(parsingDispatcher) { SduiParser.parsePlacements(text) }) {
                is ParseResult.Success -> RemoteResult.Success(parsed)
                is ParseResult.Failure -> RemoteResult.Failure(FailureReason.Unreadable(parsed.issue))
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        RemoteResult.Failure(if (e.code() == 401) FailureReason.Unauthorized else FailureReason.Http(e.code()))
    } catch (e: InterruptedIOException) {
        // OkHttp's call timeout.
        RemoteResult.Failure(FailureReason.Timeout)
    } catch (e: IOException) {
        RemoteResult.Failure(FailureReason.Network)
    }

    /** The body as text, or `null` when it is bigger than [MAX_RESPONSE_BYTES] (read at most one byte more). */
    private fun ResponseBody.readLimited(): String? = use { body ->
        if (body.contentLength() > MAX_RESPONSE_BYTES) return null
        val source = body.source()
        // true = at least MAX + 1 bytes are there; false = the stream ended first and all of it is buffered.
        if (source.request(MAX_RESPONSE_BYTES + 1)) return null
        source.buffer.readUtf8()
    }
}
