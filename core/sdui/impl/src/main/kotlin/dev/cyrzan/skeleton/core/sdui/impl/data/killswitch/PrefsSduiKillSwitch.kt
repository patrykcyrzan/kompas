package dev.cyrzan.skeleton.core.sdui.impl.data.killswitch

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.cyrzan.skeleton.core.sdui.impl.SduiConfig
import dev.cyrzan.skeleton.core.sdui.impl.SduiConfigurator
import dev.cyrzan.skeleton.core.sdui.impl.domain.SduiKillSwitch
import dev.cyrzan.skeleton.core.sdui.impl.domain.SduiSwitch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The kill switch, kept on disk: a switch-off survives a restart, so the next cold start does not fetch
 * or show anything before the config response comes back.
 */
@Singleton
internal class PrefsSduiKillSwitch @Inject constructor(
    @ApplicationContext context: Context,
) : SduiKillSwitch, SduiConfigurator {

    private val prefs = context.getSharedPreferences("sdui_kill_switch", Context.MODE_PRIVATE)

    private val mutableState = MutableStateFlow(
        SduiSwitch(
            enabled = prefs.getBoolean(KEY_ENABLED, true),
            disabledPlacements = prefs.getStringSet(KEY_DISABLED_PLACEMENTS, null).orEmpty().toSet(),
        ),
    )
    override val state: StateFlow<SduiSwitch> = mutableState.asStateFlow()

    override fun configure(config: SduiConfig?) {
        val switch = config.toSwitch()
        prefs.edit {
            putBoolean(KEY_ENABLED, switch.enabled)
            putStringSet(KEY_DISABLED_PLACEMENTS, switch.disabledPlacements)
        }
        mutableState.value = switch
    }

    private companion object {
        const val KEY_ENABLED = "enabled"
        const val KEY_DISABLED_PLACEMENTS = "disabled_placements"
    }
}

/** No SDUI part in the config = nothing switched off: the kill switch only ever acts when asked to. */
internal fun SduiConfig?.toSwitch(): SduiSwitch =
    if (this == null) SduiSwitch() else SduiSwitch(enabled = enabled, disabledPlacements = disabledPlacements)
