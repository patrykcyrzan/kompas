package dev.cyrzan.skeleton.app.config

import dev.cyrzan.skeleton.core.sdui.impl.SduiConfig
import dev.cyrzan.skeleton.core.sdui.impl.SduiConfigurator
import dev.cyrzan.skeleton.feature.chat.api.ChatConfig
import dev.cyrzan.skeleton.feature.chat.api.ChatConfigurator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class AppConfigLoaderTest {

    private class FakeConfigService(var answer: () -> AppConfigDto) : ConfigService {
        override suspend fun getConfig(): AppConfigDto = answer()
    }

    private class RecordingChatConfigurator : ChatConfigurator {
        val calls = mutableListOf<ChatConfig?>()
        override fun configure(config: ChatConfig?) {
            calls += config
        }
    }

    private class RecordingSduiConfigurator : SduiConfigurator {
        val calls = mutableListOf<SduiConfig?>()
        override fun configure(config: SduiConfig?) {
            calls += config
        }
    }

    private val chat = RecordingChatConfigurator()
    private val sdui = RecordingSduiConfigurator()

    @Test
    fun `the chat part of the response is passed to the chat`() = runTest {
        val service = FakeConfigService {
            AppConfigDto(chat = ChatConfigDto(enabled = true, channelId = "support", welcomeMessage = "Hello"))
        }

        AppConfigLoader(service, chat, sdui).load()

        assertEquals(listOf(ChatConfig(enabled = true, channelId = "support", welcomeMessage = "Hello")), chat.calls)
    }

    @Test
    fun `a response without a chat part switches the chat off`() = runTest {
        AppConfigLoader(FakeConfigService { AppConfigDto() }, chat, sdui).load()

        assertEquals(listOf<ChatConfig?>(null), chat.calls)
    }

    @Test
    fun `a failed request passes nothing on, so the chat keeps its last state`() = runTest {
        AppConfigLoader(FakeConfigService { throw IOException("offline") }, chat, sdui).load()

        assertEquals(emptyList<ChatConfig?>(), chat.calls)
        assertEquals(emptyList<SduiConfig?>(), sdui.calls)
    }

    @Test
    fun `the SDUI part of the response is passed to the kill switch`() = runTest {
        val service = FakeConfigService {
            AppConfigDto(sdui = SduiConfigDto(enabled = true, disabledPlacements = listOf("home_top_banner")))
        }

        AppConfigLoader(service, chat, sdui).load()

        val config = sdui.calls.single()!!
        assertEquals(true, config.enabled)
        assertEquals(setOf("home_top_banner"), config.disabledPlacements)
    }

    @Test
    fun `a response without an SDUI part switches nothing off`() = runTest {
        AppConfigLoader(FakeConfigService { AppConfigDto() }, chat, sdui).load()

        assertEquals(listOf<SduiConfig?>(null), sdui.calls)
    }

    @Test
    fun `SDUI part with missing fields keeps slots on`() {
        val dto = kotlinx.serialization.json.Json.decodeFromString<AppConfigDto>("""{"sdui": {}}""")
        val config = dto.sdui!!.toSduiConfig()
        assertEquals(true, config.enabled)
        assertEquals(emptySet<String>(), config.disabledPlacements)
    }
}
