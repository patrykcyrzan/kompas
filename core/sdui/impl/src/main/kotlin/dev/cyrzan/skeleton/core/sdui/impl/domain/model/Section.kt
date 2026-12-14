package dev.cyrzan.skeleton.core.sdui.impl.domain.model

/** One server-driven section, as the engine works with it. The component types come with the mapper (SDUI-8). */
internal interface Section {
    /** Stable and unique within its placement. */
    val id: String

    /** The component type, e.g. `hero_banner`. */
    val type: String
}
