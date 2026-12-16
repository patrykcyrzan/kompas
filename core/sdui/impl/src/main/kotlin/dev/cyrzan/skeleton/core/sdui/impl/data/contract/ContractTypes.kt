package dev.cyrzan.skeleton.core.sdui.impl.data.contract

// Names of the contract (`contract/sdui/placements.schema.json`) in one place. They are a contract with
// the backend: add new ones, never rename – a renamed type is an unknown type for every released app.
// ContractTypesTest keeps these lists equal to the schema's.

/** `type` of a section. */
internal enum class ComponentType(val wireName: String) {
    HeroBanner("hero_banner"),
    InfoCard("info_card"),
    ShortcutRow("shortcut_row"),
    ;

    companion object {
        private val byWireName = entries.associateBy { it.wireName }

        /** `null` = a type this app version does not know: the section is skipped and reported, never an error. */
        fun fromWire(name: String): ComponentType? = byWireName[name]
    }
}

/** `type` of an action. */
internal enum class ActionType(val wireName: String) {
    Navigate("navigate"),
    OpenWebView("open_webview"),
    OpenExternal("open_external"),
    TrackEvent("track_event"),
    Composite("composite"),
    ;

    companion object {
        private val byWireName = entries.associateBy { it.wireName }

        /** `null` = an action this app version does not know: it becomes [ActionDto.Unknown] and never runs. */
        fun fromWire(name: String?): ActionType? = name?.let(byWireName::get)
    }
}
