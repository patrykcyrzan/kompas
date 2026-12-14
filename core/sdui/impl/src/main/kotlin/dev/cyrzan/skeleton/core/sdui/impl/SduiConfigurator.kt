package dev.cyrzan.skeleton.core.sdui.impl

/**
 * How the app hands SDUI its part of the global config response (`GET /v1/config`) – the client-side
 * kill switch. It works even when the SDUI backend itself is down, because the config comes from
 * another endpoint and the last value is kept on the device.
 *
 * Call it after every config response; `null` (no SDUI part) means "nothing switched off".
 * When the config request fails, don't call it – the last state stays.
 */
interface SduiConfigurator {
    fun configure(config: SduiConfig?)
}

/**
 * @param enabled `false` collapses every slot at once and stops all SDUI requests.
 * @param disabledPlacements slots collapsed one by one, e.g. a broken campaign in `home_top_banner`.
 */
class SduiConfig(
    val enabled: Boolean,
    val disabledPlacements: Set<String>,
)
