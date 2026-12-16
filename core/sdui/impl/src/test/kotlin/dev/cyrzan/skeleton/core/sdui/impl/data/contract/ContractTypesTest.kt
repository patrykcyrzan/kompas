package dev.cyrzan.skeleton.core.sdui.impl.data.contract

import dev.cyrzan.skeleton.core.sdui.impl.Fixtures
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The app and the JSON Schema must name the same component and action types. */
class ContractTypesTest {

    private val defs = Json.parseToJsonElement(Fixtures.schema()).jsonObject.getValue("\$defs").jsonObject

    @Test
    fun `component types match the schema`() {
        val schemaTypes = defs.getValue("section").jsonObject
            .getValue("properties").jsonObject
            .getValue("type").jsonObject
            .getValue("enum").jsonArray
            .map { it.jsonPrimitive.content }
        assertEquals(schemaTypes.toSet(), ComponentType.entries.map { it.wireName }.toSet())
    }

    @Test
    fun `action types match the schema`() {
        val schemaTypes = defs.getValue("action").jsonObject
            .getValue("oneOf").jsonArray
            .map { variant ->
                (variant.jsonObject.getValue("properties").jsonObject.getValue("type") as JsonObject)
                    .getValue("const").jsonPrimitive.content
            }
        assertEquals(schemaTypes.toSet(), ActionType.entries.map { it.wireName }.toSet())
    }

    @Test
    fun `unknown wire names are not types`() {
        assertNull(ComponentType.fromWire("video_carousel"))
        assertNull(ActionType.fromWire("api_call"))
        assertNull(ActionType.fromWire(null))
        assertEquals(ComponentType.HeroBanner, ComponentType.fromWire("hero_banner"))
        assertEquals(ActionType.OpenWebView, ActionType.fromWire("open_webview"))
    }
}
