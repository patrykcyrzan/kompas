package dev.cyrzan.skeleton.core.sdui.impl.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import dev.cyrzan.skeleton.core.designsystem.theme.SkeletonTheme
import dev.cyrzan.skeleton.core.sdui.impl.actions.SduiAction
import dev.cyrzan.skeleton.core.sdui.impl.ui.model.BannerStyle
import dev.cyrzan.skeleton.core.sdui.impl.ui.model.HeroBannerUi
import dev.cyrzan.skeleton.core.sdui.impl.ui.model.InfoCardUi
import dev.cyrzan.skeleton.core.sdui.impl.ui.model.SectionAnalytics
import dev.cyrzan.skeleton.core.sdui.impl.ui.model.Severity
import dev.cyrzan.skeleton.core.sdui.impl.ui.model.ShortcutRowUi
import dev.cyrzan.skeleton.core.sdui.impl.ui.model.ShortcutUi

private fun analytics(type: String) = SectionAnalytics("preview", type, impressionId = null, experiments = emptyList())

private val navigate = SduiAction.Navigate("myapp://settings")

private val previewSections = listOf(
    HeroBannerUi(
        id = "hero",
        analytics = analytics("hero_banner"),
        title = "Nowa oferta sezonowa",
        subtitle = "Zyskaj 10% rabatu na pierwsze zamówienie.",
        image = null,
        style = BannerStyle.Accent,
        ctaLabel = "Zobacz ofertę",
        action = navigate,
    ),
    ShortcutRowUi(
        id = "row",
        analytics = analytics("shortcut_row"),
        items = listOf(
            ShortcutUi("s", "Szukaj", "search", null, navigate),
            ShortcutUi("o", "Zamówienia", "cart", "Nowość", navigate),
            ShortcutUi("h", "Pomoc", "unknown_icon", null, navigate),
        ),
    ),
    InfoCardUi(
        id = "card",
        analytics = analytics("info_card"),
        severity = Severity.Warning,
        icon = "warning",
        title = "Przerwa techniczna",
        body = "W niedzielę w godz. 02:00–04:00 płatności będą niedostępne.",
        action = null,
    ),
)

@Preview(name = "Light", widthDp = 360)
@Preview(name = "Dark", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Font 1.5x", widthDp = 360, fontScale = 1.5f)
@Preview(name = "Tablet", widthDp = 900)
@Composable
private fun SduiSectionsPreview() {
    SkeletonTheme(dynamicColor = false) {
        Column(Modifier.background(MaterialTheme.colorScheme.background)) {
            previewSections.forEach { SduiSectionRenderer(it, onAction = { _, _ -> }) }
        }
    }
}
