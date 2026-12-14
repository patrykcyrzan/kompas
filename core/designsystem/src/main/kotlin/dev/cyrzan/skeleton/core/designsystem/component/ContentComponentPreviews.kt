package dev.cyrzan.skeleton.core.designsystem.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.cyrzan.skeleton.core.designsystem.theme.SkeletonTheme

// Previews of the content components: light / dark, long texts, large font.

@Preview(name = "Light", widthDp = 360)
@Preview(name = "Dark", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Font 1.5x", widthDp = 360, fontScale = 1.5f)
@Composable
private fun ContentComponentsPreview() {
    SkeletonTheme(dynamicColor = false) {
        Column(
            modifier = Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DsHeroBanner(
                title = "Nowa oferta sezonowa",
                subtitle = "Zyskaj 10% rabatu na pierwsze zamówienie.",
                style = DsBannerStyle.Accent,
                image = { Spacer(it.background(MaterialTheme.colorScheme.surfaceVariant)) },
                ctaLabel = "Zobacz ofertę",
                onClick = {},
            )
            DsHeroBanner(
                title = "Bardzo długi tytuł banera, który nie mieści się w jednej linii i zawija się na kolejne",
                subtitle = "Długi opis ".repeat(12),
                style = DsBannerStyle.Primary,
            )
            DsInfoCard(
                title = "Przerwa techniczna",
                body = "W niedzielę w godz. 02:00–04:00 płatności będą niedostępne.",
                severity = DsSeverity.Warning,
            )
            DsShortcutRow(
                items = listOf(
                    DsShortcut("1", "Szukaj", DsIcons.named("search"), null) {},
                    DsShortcut("2", "Zamówienia", DsIcons.named("cart"), "Nowość") {},
                    DsShortcut("3", "Bardzo długa etykieta skrótu", DsIcons.named("info"), null) {},
                ),
            )
        }
    }
}
