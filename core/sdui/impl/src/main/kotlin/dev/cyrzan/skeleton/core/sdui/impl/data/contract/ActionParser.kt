package dev.cyrzan.skeleton.core.sdui.impl.data.contract

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * Reads actions. Never fails: anything it cannot read – an unknown type or a known one without its
 * fields – becomes [ActionDto.Unknown], so it disables only what would trigger it, not the whole section.
 */
internal object ActionParser {

    fun parse(element: JsonElement, issues: MutableList<ParseIssue>): ActionDto {
        val action = element as? JsonObject
            ?: return ActionDto.Unknown(null).also { issues += ParseIssue.UnknownAction(null) }
        val type = action.string("type")
        val parsed = when (ActionType.fromWire(type)) {
            ActionType.Navigate -> action.string("deeplink")?.let(ActionDto::Navigate)
            ActionType.OpenWebView -> action.string("url")?.let { ActionDto.OpenWebView(url = it, title = action.string("title")) }
            ActionType.OpenExternal -> action.string("url")?.let(ActionDto::OpenExternal)
            ActionType.TrackEvent -> action.string("name")?.let { name -> ActionDto.TrackEvent(name, action.stringParams()) }
            ActionType.Composite -> (action["actions"] as? JsonArray)?.let { list ->
                ActionDto.Composite(list.map { parse(it, issues) })
            }
            null -> null
        }
        return parsed ?: ActionDto.Unknown(type).also { issues += ParseIssue.UnknownAction(type) }
    }

    /** `params` as strings; values that are not primitives are skipped. */
    private fun JsonObject.stringParams(): Map<String, String> =
        (this["params"] as? JsonObject).orEmpty()
            .mapNotNull { (key, value) -> (value as? JsonPrimitive)?.contentOrNull?.let { key to it } }
            .toMap()
}
