package dev.cyrzan.skeleton.core.sdui.impl.data.contract

import dev.cyrzan.skeleton.core.sdui.impl.Fixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SduiParserTest {

    @Test
    fun `valid fixture - every component and action is read`() {
        val result = parse("valid")

        assertEquals(listOf("exp_home_banner:variant_b"), result.experiments)
        assertEquals(setOf("home_top_banner", "home_bottom_info", "profile_top"), result.placements.keys)
        assertEquals(emptyList<ParseIssue>(), result.issues)

        val (hero, row) = result.placements.getValue("home_top_banner")
        assertEquals("sec_hero_spring_2026", hero.id)
        assertEquals("banner_spring_2026", hero.analytics.impressionId)
        val heroData = hero.data as HeroBannerDataDto
        assertEquals("Nowa oferta sezonowa", heroData.title)
        assertEquals(BannerStyleDto.Accent, heroData.style)
        assertEquals(ImageRatioDto.Wide16x9, heroData.image?.ratio)
        assertEquals(
            ActionDto.Composite(
                listOf(
                    ActionDto.TrackEvent("sdui_spring_offer_opened", mapOf("campaign" to "spring_2026")),
                    ActionDto.Navigate("https://app.example.com/items/7"),
                ),
            ),
            hero.action,
        )

        val items = (row.data as ShortcutRowDataDto).items
        assertEquals(listOf("qa_search", "qa_orders", "qa_help", "qa_call"), items.map { it.id })
        assertEquals(ActionDto.OpenWebView("https://example.com/help", "Pomoc"), items[2].action)
        assertEquals(ActionDto.OpenExternal("tel:+48123456789"), items[3].action)

        val card = result.placements.getValue("home_bottom_info").single().data as InfoCardDataDto
        assertEquals(SeverityDto.Warning, card.severity)

        // An empty list is a hidden slot, not an error.
        assertEquals(emptyList<SectionDto>(), result.placements.getValue("profile_top"))
    }

    @Test
    fun `broken sections and tiles are dropped alone`() {
        val result = parse("broken_section")

        val top = result.placements.getValue("home_top_banner")
        assertEquals(listOf("sec_ok_banner", "sec_row_with_bad_item"), top.map { it.id })
        assertEquals(listOf("ok_1", "ok_2"), (top[1].data as ShortcutRowDataDto).items.map { it.id })

        // A placement that is not a list hides only itself.
        assertEquals(emptyList<SectionDto>(), result.placements.getValue("home_bottom_info"))

        assertTrue(ParseIssue.MalformedSection("home_top_banner", 0, "hero_banner") in result.issues)
        assertTrue(ParseIssue.MalformedSection("home_top_banner", 1, "info_card") in result.issues)
        assertTrue(ParseIssue.MalformedItem("home_top_banner", "sec_row_with_bad_item", 1) in result.issues)
        assertTrue(ParseIssue.MalformedItem("home_top_banner", "sec_row_with_bad_item", 2) in result.issues)
        assertTrue(ParseIssue.MalformedPlacement("home_bottom_info") in result.issues)
    }

    @Test
    fun `unknown types, actions, enums and fields do not break the response`() {
        val result = parse("unknown")

        val sections = result.placements.getValue("home_top_banner")
        assertEquals(listOf("sec_banner_dead_action", "sec_card_unknown_enum", "sec_row_unknown_actions"), sections.map { it.id })
        assertTrue(ParseIssue.UnknownComponent("home_top_banner", "video_carousel") in result.issues)

        val banner = sections[0]
        assertEquals(BannerStyleDto.Surface, (banner.data as HeroBannerDataDto).style)
        assertEquals(ActionDto.Unknown("api_call"), banner.action)

        val card = sections[1].data as InfoCardDataDto
        assertEquals(SeverityDto.Info, card.severity)
        assertEquals("rocket", card.icon)

        val items = (sections[2].data as ShortcutRowDataDto).items
        assertEquals(ActionDto.Unknown("dismiss_section"), items[0].action)
        assertEquals(ActionDto.Navigate("myapp://settings"), items[1].action)
    }

    @Test
    fun `newer schemaVersion is incompatible`() {
        val result = SduiParser.parsePlacements(Fixtures.read("future_schema"))
        assertEquals(ParseResult.Failure(ParseIssue.IncompatibleSchema(2)), result)
    }

    @Test
    fun `garbage and missing envelope fail as a whole`() {
        assertTrue(SduiParser.parsePlacements("<html>") is ParseResult.Failure)
        assertTrue(SduiParser.parsePlacements("[]") is ParseResult.Failure)
        assertTrue(SduiParser.parsePlacements("""{"placements": {}}""") is ParseResult.Failure)
        assertTrue(SduiParser.parsePlacements("""{"schemaVersion": 1}""") is ParseResult.Failure)
    }

    @Test
    fun `sections and items over the limits are cut off`() {
        val tiles = (1..40).joinToString(",") {
            """{"id": "t$it", "label": "T$it", "action": {"type": "navigate", "deeplink": "myapp://settings"}}"""
        }
        val sections = (1..60).joinToString(",") { """{"id": "s$it", "type": "info_card", "data": {"title": "t", "body": "b"}}""" }
        val body = """
            {"schemaVersion": 1, "placements": {
              "many": [$sections],
              "row": [{"id": "r", "type": "shortcut_row", "data": {"items": [$tiles]}}]
            }}
        """.trimIndent()

        val result = SduiParser.parsePlacements(body) as ParseResult.Success

        assertEquals(MAX_SECTIONS, result.placements.getValue("many").size)
        assertEquals(MAX_ITEMS, (result.placements.getValue("row").single().data as ShortcutRowDataDto).items.size)
        assertTrue(ParseIssue.Truncated("many", "sections", 10) in result.issues)
        assertTrue(ParseIssue.Truncated("row", "items of r", 10) in result.issues)
    }

    @Test
    fun `malformed known action becomes unknown`() {
        val issues = mutableListOf<ParseIssue>()
        val action = SduiParser.parseAction(
            SduiJson.parseToJsonElement("""{"type": "navigate"}"""),
            issues,
        )
        assertEquals(ActionDto.Unknown("navigate"), action)
        assertEquals(listOf(ParseIssue.UnknownAction("navigate")), issues)
    }

    private fun parse(fixture: String) = SduiParser.parsePlacements(Fixtures.read(fixture)) as ParseResult.Success
}
