package dev.cyrzan.skeleton.core.sdui.impl.ui.mapper

import dev.cyrzan.skeleton.core.sdui.impl.Fixtures
import dev.cyrzan.skeleton.core.sdui.impl.actions.ActionMapper
import dev.cyrzan.skeleton.core.sdui.impl.actions.SduiAction
import dev.cyrzan.skeleton.core.sdui.impl.contract.ParseResult
import dev.cyrzan.skeleton.core.sdui.impl.contract.SduiParser
import dev.cyrzan.skeleton.core.sdui.impl.data.Placement
import dev.cyrzan.skeleton.core.sdui.impl.ui.model.BannerStyle
import dev.cyrzan.skeleton.core.sdui.impl.ui.model.HeroBannerUi
import dev.cyrzan.skeleton.core.sdui.impl.ui.model.ImageRatio
import dev.cyrzan.skeleton.core.sdui.impl.ui.model.InfoCardUi
import dev.cyrzan.skeleton.core.sdui.impl.ui.model.Severity
import dev.cyrzan.skeleton.core.sdui.impl.ui.model.ShortcutRowUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SduiMapperTest {

    private val mapper = SduiMapper(
        imageHosts = setOf("picsum.photos", "cdn.example.com"),
        actionMapper = ActionMapper(webViewHosts = setOf("example.com")),
    )

    @Test
    fun `valid fixture maps every component`() {
        val mapped = mapFixture("valid")

        val (hero, row) = mapped.sections.getValue("home_top_banner")
        hero as HeroBannerUi
        assertEquals("Nowa oferta sezonowa", hero.title)
        assertEquals("Zobacz ofertę", hero.ctaLabel)
        assertEquals(BannerStyle.Accent, hero.style)
        assertEquals(ImageRatio.Wide16x9, hero.image!!.ratio)
        assertEquals("https://picsum.photos/id/1048/1280/720", hero.image!!.urlFor(darkTheme = true))
        assertEquals("https://picsum.photos/id/1043/1280/720", hero.image!!.urlFor(darkTheme = false))
        assertEquals("banner_spring_2026", hero.analytics.impressionId)
        assertEquals("hero_banner", hero.contentType)
        assertEquals(listOf("exp_home_banner:variant_b"), hero.analytics.experiments)
        assertTrue(hero.action is SduiAction.Composite)

        assertEquals(4, (row as ShortcutRowUi).items.size)
        val card = mapped.sections.getValue("home_bottom_info").single() as InfoCardUi
        assertEquals(Severity.Warning, card.severity)
        assertEquals(emptyList<MapperIssue>(), mapped.issues)
    }

    @Test
    fun `unknown action hides the CTA and dead tiles are dropped`() {
        val mapped = mapFixture("unknown")
        val (banner, card, row) = mapped.sections.getValue("home_top_banner")

        banner as HeroBannerUi
        assertNull(banner.ctaLabel)
        assertNull(banner.action)
        assertEquals(BannerStyle.Surface, banner.style)
        assertTrue(MapperIssue.DeadCta("home_top_banner", "sec_banner_dead_action") in mapped.issues)

        assertEquals(Severity.Info, (card as InfoCardUi).severity)
        assertEquals(listOf("alive"), (row as ShortcutRowUi).items.map { it.id })
    }

    @Test
    fun `blank required texts drop the section`() {
        val mapped = mapJson(
            """
            [
              {"id": "a", "type": "hero_banner", "data": {"title": "   "}},
              {"id": "b", "type": "info_card", "data": {"title": "T", "body": ""}},
              {"id": "c", "type": "info_card", "data": {"title": " T ", "body": " B "}}
            ]
            """,
        )
        val card = mapped.sections.getValue("p").single() as InfoCardUi
        assertEquals("T", card.title)
        assertEquals("B", card.body)
        assertEquals(2, mapped.issues.count { it is MapperIssue.DroppedSection })
    }

    @Test
    fun `duplicate and malformed ids are dropped`() {
        val mapped = mapJson(
            """
            [
              {"id": "same", "type": "info_card", "data": {"title": "1", "body": "b"}},
              {"id": "same", "type": "info_card", "data": {"title": "2", "body": "b"}},
              {"id": "has space", "type": "info_card", "data": {"title": "3", "body": "b"}}
            ]
            """,
        )
        assertEquals(listOf("1"), mapped.sections.getValue("p").map { (it as InfoCardUi).title })
    }

    @Test
    fun `images only over https from allowed hosts`() {
        fun imageOf(url: String, darkUrl: String? = null): Any? {
            val dark = darkUrl?.let { ", \"darkUrl\": \"$it\"" }.orEmpty()
            val mapped = mapJson("""[{"id": "a", "type": "hero_banner", "data": {"title": "T", "image": {"url": "$url"$dark}}}]""")
            return (mapped.sections.getValue("p").single() as HeroBannerUi).image
        }
        assertTrue(imageOf("https://cdn.example.com/a.webp") != null)
        assertTrue(imageOf("https://img.cdn.example.com/a.webp") != null)
        assertNull(imageOf("http://cdn.example.com/a.webp"))
        assertNull(imageOf("https://cdn.example.com.evil.net/a.webp"))
        assertNull(imageOf("https://cdn.example.com@evil.net/a.webp"))
        assertNull(imageOf("https://evil.net/a.webp"))
        assertNull(imageOf("not a url"))

        val image = mapJson(
            """[{"id": "a", "type": "hero_banner", "data": {"title": "T", "image": {"url": "https://cdn.example.com/a", "darkUrl": "https://evil.net/b"}}}]""",
        ).sections.getValue("p").single() as HeroBannerUi
        assertEquals("https://cdn.example.com/a", image.image!!.urlFor(darkTheme = true))
    }

    @Test
    fun `banner without action is not clickable and has no CTA`() {
        val banner = mapJson("""[{"id": "a", "type": "hero_banner", "data": {"title": "T", "ctaLabel": "Go"}}]""")
            .sections.getValue("p").single() as HeroBannerUi
        assertNull(banner.action)
        assertNull(banner.ctaLabel)
    }

    @Test
    fun `composite with tracking only is not an action`() {
        val banner = mapJson(
            """[{"id": "a", "type": "hero_banner", "data": {"title": "T", "ctaLabel": "Go"},
                "action": {"type": "composite", "actions": [{"type": "track_event", "name": "sdui_x"}, {"type": "api_call"}]}}]""",
        ).sections.getValue("p").single() as HeroBannerUi
        assertNull(banner.action)
    }

    @Test
    fun `row without any usable tile is dropped`() {
        val mapped = mapJson(
            """[{"id": "r", "type": "shortcut_row", "data": {"items": [{"id": "x", "label": "X", "action": {"type": "api_call"}}]}}]""",
        )
        assertEquals(emptyList<Any>(), mapped.sections.getValue("p"))
    }

    private fun mapFixture(name: String): MappedPlacements {
        val parsed = SduiParser.parsePlacements(Fixtures.read(name)) as ParseResult.Success
        return mapper.map(parsed.placements.mapValues { Placement(it.value, parsed.experiments) })
    }

    private fun mapJson(sections: String): MappedPlacements {
        val parsed = SduiParser.parsePlacements("""{"schemaVersion": 1, "placements": {"p": $sections}}""") as ParseResult.Success
        return mapper.map(parsed.placements.mapValues { Placement(it.value, emptyList()) })
    }
}
