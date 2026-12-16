package dev.cyrzan.skeleton.core.sdui.impl.domain

/** Why placements could not be loaded. Every failure ends the same way for the user – a collapsed slot; the reason is for monitoring. */
internal sealed interface FailureReason {
    data object Timeout : FailureReason
    data object Network : FailureReason

    /** 401: a silent collapse. Never sign the user out or open login because of a slot. */
    data object Unauthorized : FailureReason
    data class Http(val code: Int) : FailureReason
    data object TooLarge : FailureReason

    /** Not a placements response at all. [reason] is ours (a fixed text), never content from the response. */
    data class Malformed(val reason: String) : FailureReason

    /** A response envelope newer than this app understands (`schemaVersion`). */
    data class IncompatibleSchema(val version: Int) : FailureReason
}
