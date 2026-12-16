package dev.cyrzan.skeleton.core.sdui.impl.ui.action

import androidx.navigation3.runtime.NavKey
import dev.cyrzan.skeleton.core.analytics.Analytics
import dev.cyrzan.skeleton.core.analytics.AnalyticsEvent
import dev.cyrzan.skeleton.core.analytics.DataClass
import dev.cyrzan.skeleton.core.navigation.Navigator
import dev.cyrzan.skeleton.core.navigation.OpenLinkResult
import dev.cyrzan.skeleton.core.navigation.ResultKey
import dev.cyrzan.skeleton.core.sdui.impl.SduiHostBindings
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.SduiAction
import org.junit.Assert.assertEquals
import org.junit.Test

class SduiActionDispatcherTest {

    private data class WebPage(val url: String, val title: String?) : NavKey

    private class FakeNavigator(var linkResult: OpenLinkResult = OpenLinkResult.Opened) : Navigator {
        val links = mutableListOf<String>()
        val navigated = mutableListOf<NavKey>()
        override fun navigate(key: NavKey) { navigated += key }
        override fun goBack() = true
        override fun <T : Any> goBackWithResult(key: ResultKey<T>, result: T) = Unit
        override fun closeFlow() = Unit
        override fun openLink(uri: String): OpenLinkResult = linkResult.also { links += uri }
        override fun resumePendingLink() = false
    }

    private val navigator = FakeNavigator()
    private val events = mutableListOf<AnalyticsEvent>()
    private val opened = mutableListOf<String>()
    private val issues = mutableListOf<ActionIssue>()
    private var externalSucceeds = true

    private val dispatcher = SduiActionDispatcher(
        navigator = navigator,
        bindings = object : SduiHostBindings {
            override val imageHosts = emptySet<String>()
            override val webViewHosts = setOf("example.com")
            override fun webPage(url: String, title: String?): NavKey = WebPage(url, title)
        },
        analytics = object : Analytics {
            override fun track(event: AnalyticsEvent) { events += event }
            override fun identify(userId: String?) = Unit
        },
        openExternally = { url -> opened += url; externalSucceeds },
        onIssue = { issues += it },
    )

    @Test
    fun `navigate goes through the deep link resolver`() {
        dispatcher.dispatch(SduiAction.Navigate("https://app.example.com/items/7"))
        assertEquals(listOf("https://app.example.com/items/7"), navigator.links)
        assertEquals(emptyList<ActionIssue>(), issues)
    }

    @Test
    fun `blocked and unsupported links are not opened anywhere else`() {
        navigator.linkResult = OpenLinkResult.Blocked
        dispatcher.dispatch(SduiAction.Navigate("myapp://payments/1"))
        navigator.linkResult = OpenLinkResult.Unsupported
        dispatcher.dispatch(SduiAction.Navigate("https://evil.net/"))

        assertEquals(listOf(ActionIssue.LinkBlocked, ActionIssue.LinkUnsupported), issues)
        assertEquals(emptyList<String>(), opened)
        assertEquals(emptyList<NavKey>(), navigator.navigated)
    }

    @Test
    fun `web view opens the app's web page screen`() {
        dispatcher.dispatch(SduiAction.OpenWebView("https://example.com/help", "Pomoc"))
        assertEquals(listOf<NavKey>(WebPage("https://example.com/help", "Pomoc")), navigator.navigated)
    }

    @Test
    fun `external opens another app and reports when nothing could`() {
        dispatcher.dispatch(SduiAction.OpenExternal("tel:+48123"))
        externalSucceeds = false
        dispatcher.dispatch(SduiAction.OpenExternal("mailto:a@b.c"))

        assertEquals(listOf("tel:+48123", "mailto:a@b.c"), opened)
        assertEquals(listOf<ActionIssue>(ActionIssue.ExternalFailed), issues)
    }

    @Test
    fun `server event params need consent`() {
        dispatcher.dispatch(SduiAction.TrackEvent("sdui_offer", mapOf("campaign" to "spring")))

        val event = events.single()
        assertEquals("sdui_offer", event.name)
        assertEquals(DataClass.PSEUDONYMOUS, event.params.single().dataClass)
        assertEquals(emptyList<Any>(), event.anonymized().params)
    }

    @Test
    fun `composite runs in order`() {
        dispatcher.dispatch(
            SduiAction.Composite(listOf(SduiAction.TrackEvent("sdui_a", emptyMap()), SduiAction.Navigate("myapp://settings"))),
        )
        assertEquals(listOf("sdui_a"), events.map { it.name })
        assertEquals(listOf("myapp://settings"), navigator.links)
    }
}
