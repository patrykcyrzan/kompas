package dev.cyrzan.skeleton.core.sdui.impl.data.mapper

import dev.cyrzan.skeleton.core.sdui.impl.data.contract.ActionDto
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.SduiAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ActionMapperTest {

    private val mapper = ActionMapper(webViewHosts = setOf("example.com"))

    @Test
    fun `navigate passes any non-blank link - the deep link resolver validates it`() {
        assertEquals(SduiAction.Navigate("myapp://settings"), mapper.map(ActionDto.Navigate(" myapp://settings ")))
        assertNull(mapper.map(ActionDto.Navigate("  ")))
    }

    @Test
    fun `web view only for https pages on the allowlist`() {
        assertEquals(SduiAction.OpenWebView("https://example.com/help", "Pomoc"), mapper.map(ActionDto.OpenWebView("https://example.com/help", "Pomoc")))
        assertEquals(SduiAction.OpenWebView("https://help.example.com/a", null), mapper.map(ActionDto.OpenWebView("https://help.example.com/a", " ")))
        assertNull(mapper.map(ActionDto.OpenWebView("http://example.com/help", null)))
        assertNull(mapper.map(ActionDto.OpenWebView("https://example.com.evil.net/", null)))
        assertNull(mapper.map(ActionDto.OpenWebView("https://example.com@evil.net/", null)))
        assertNull(mapper.map(ActionDto.OpenWebView("https://evil.net/", null)))
    }

    @Test
    fun `external only for https, tel and mailto`() {
        listOf("https://example.org/status", "tel:+48123456789", "mailto:help@example.com").forEach { url ->
            assertEquals(SduiAction.OpenExternal(url), mapper.map(ActionDto.OpenExternal(url)))
        }
        listOf(
            "http://example.org",
            "intent://scan#Intent;scheme=zxing;end",
            "javascript:alert(1)",
            "file:///data/data/x",
            "content://x/y",
            "sms:123",
            "tel:",
            "not a uri",
        ).forEach { url -> assertNull(url, mapper.map(ActionDto.OpenExternal(url))) }
    }

    @Test
    fun `track events need the sdui_ prefix and keep only sane params`() {
        assertNull(mapper.map(ActionDto.TrackEvent("screen_viewed", emptyMap())))
        assertNull(mapper.map(ActionDto.TrackEvent("sdui_", emptyMap())))
        assertNull(mapper.map(ActionDto.TrackEvent("sdui_Upper", emptyMap())))

        val params = mapOf("campaign" to "spring", "Bad Key" to "x", "long" to "x".repeat(101))
        assertEquals(
            SduiAction.TrackEvent("sdui_offer_opened", mapOf("campaign" to "spring")),
            mapper.map(ActionDto.TrackEvent("sdui_offer_opened", params)),
        )
    }

    @Test
    fun `composite keeps the runnable actions`() {
        val composite = ActionDto.Composite(
            listOf(
                ActionDto.TrackEvent("sdui_x", emptyMap()),
                ActionDto.OpenExternal("javascript:alert(1)"),
                ActionDto.Navigate("myapp://settings"),
            ),
        )
        assertEquals(
            SduiAction.Composite(listOf(SduiAction.TrackEvent("sdui_x", emptyMap()), SduiAction.Navigate("myapp://settings"))),
            mapper.map(composite),
        )
        assertNull(mapper.map(ActionDto.Composite(listOf(ActionDto.TrackEvent("sdui_x", emptyMap())))))
    }

    @Test
    fun `unknown and missing actions are not actions`() {
        assertNull(mapper.map(null))
        assertNull(mapper.map(ActionDto.Unknown("api_call")))
    }
}
