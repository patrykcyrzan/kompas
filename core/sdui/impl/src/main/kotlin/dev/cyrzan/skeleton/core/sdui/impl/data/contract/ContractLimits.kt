package dev.cyrzan.skeleton.core.sdui.impl.data.contract

// Limits of what the client accepts – a broken or misconfigured response must not freeze or flood the screen.
// Above them the rest is cut off and reported (ParseIssue.Truncated), never an error.

/** Highest `schemaVersion` (the envelope) this app understands. A higher one = incompatible response. */
internal const val SUPPORTED_SCHEMA_VERSION = 1

/** Max sections per placement. */
internal const val MAX_SECTIONS = 50

/** Max elements of a collection inside a section (e.g. shortcut tiles). */
internal const val MAX_ITEMS = 30
