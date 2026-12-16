package dev.cyrzan.skeleton.core.sdui.impl.data.mapper

import dev.cyrzan.skeleton.core.sdui.impl.data.contract.ActionDto
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.SduiAction

/** Maps actions as sent to actions that may run; `null` = drop whatever would trigger it. */
internal class ActionMapper {

    fun map(action: ActionDto?): SduiAction? = when (action) {
        null, is ActionDto.Unknown -> null
        is ActionDto.Navigate -> action.deeplink.takeIf { it.isNotBlank() }?.let(SduiAction::Navigate)
        is ActionDto.OpenWebView -> SduiAction.OpenWebView(action.url, action.title?.takeIf { it.isNotBlank() })
        is ActionDto.OpenExternal -> SduiAction.OpenExternal(action.url)
        is ActionDto.TrackEvent -> SduiAction.TrackEvent(action.name, action.params)
        is ActionDto.Composite -> {
            val actions = action.actions.mapNotNull(::map)
            // Only tracking left = a tap that visibly does nothing: not an action.
            if (actions.all { it is SduiAction.TrackEvent }) null else SduiAction.Composite(actions)
        }
    }
}
