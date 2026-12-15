package dev.cyrzan.skeleton.core.sdui.impl.debug

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.AndroidEntryPoint
import dev.cyrzan.skeleton.core.designsystem.theme.SkeletonTheme
import dev.cyrzan.skeleton.core.navigation.LocalNavigator
import dev.cyrzan.skeleton.core.navigation.Navigator
import dev.cyrzan.skeleton.core.navigation.OpenLinkResult
import dev.cyrzan.skeleton.core.navigation.ResultKey
import dev.cyrzan.skeleton.core.sdui.api.SduiPlacementsState
import dev.cyrzan.skeleton.core.sdui.api.sduiSlotItems
import dev.cyrzan.skeleton.core.sdui.impl.actions.SduiActionRuntime
import dev.cyrzan.skeleton.core.sdui.impl.analytics.ImpressionLog
import dev.cyrzan.skeleton.core.sdui.impl.contract.ParseResult
import dev.cyrzan.skeleton.core.sdui.impl.contract.SduiParser
import dev.cyrzan.skeleton.core.sdui.impl.data.Placement
import dev.cyrzan.skeleton.core.sdui.impl.ui.SduiUiState
import dev.cyrzan.skeleton.core.sdui.impl.ui.mapper.SduiMapper
import javax.inject.Inject

/**
 * Debug-only preview of SDUI responses, for developers and QA: every golden fixture
 * (`contract/sdui/fixtures`) through the real parser, mapper and components, with what was dropped and why.
 * Also simulates the states a slot collapses in (failure, timeout, kill switch).
 *
 * Taps go through the real dispatcher and analytics, but navigation only shows a toast – there is no
 * app back stack here.
 */
@AndroidEntryPoint
class SduiDebugActivity : ComponentActivity() {

    @Inject
    internal lateinit var mapper: SduiMapper

    @Inject
    internal lateinit var runtime: SduiActionRuntime

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val fixtures = assets.list("").orEmpty().filter { it.endsWith(".json") }.sorted()
        val navigator = ToastNavigator()

        setContent {
            SkeletonTheme {
                CompositionLocalProvider(LocalNavigator provides navigator) {
                    Scaffold { padding ->
                        var fixture by rememberSaveable { mutableStateOf(fixtures.firstOrNull()) }
                        var collapsed by rememberSaveable { mutableStateOf(false) }
                        val preview = remember(fixture) { fixture?.let(::load) }

                        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
                            item(key = "controls") {
                                Controls(
                                    fixtures = fixtures,
                                    selected = fixture,
                                    onSelect = { fixture = it },
                                    collapsed = collapsed,
                                    onCollapsedChange = { collapsed = it },
                                )
                            }
                            when {
                                preview == null -> Unit
                                collapsed -> item(key = "collapsed") {
                                    Note("Failure, timeout, 401 or kill switch: every slot is empty – 0 dp, no error screen.")
                                }
                                else -> {
                                    preview.placementIds.forEach { placementId ->
                                        item(key = "header:$placementId") {
                                            Header("$placementId (${preview.state.blocks(placementId).size})")
                                        }
                                        sduiSlotItems(preview.state, placementId)
                                    }
                                    item(key = "issues") { Issues(preview.issues) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private class Preview(val placementIds: List<String>, val state: SduiPlacementsState, val issues: List<String>)

    private fun load(fixture: String): Preview {
        val body = assets.open(fixture).bufferedReader().use { it.readText() }
        return when (val parsed = SduiParser.parsePlacements(body)) {
            is ParseResult.Failure -> Preview(emptyList(), SduiPlacementsState.Empty, listOf("Whole response rejected: ${parsed.issue}"))
            is ParseResult.Success -> {
                val placements = parsed.placements.mapValues { Placement(it.value, parsed.experiments) }
                val mapped = mapper.map(placements)
                Preview(
                    placementIds = placements.keys.toList(),
                    state = SduiUiState(mapped.sections, runtime, ImpressionLog()),
                    issues = parsed.issues.map { "parser: $it" } + mapped.issues.map { "mapper: $it" },
                )
            }
        }
    }

    private inner class ToastNavigator : Navigator {
        override fun navigate(key: NavKey) = toast("navigate($key)")
        override fun goBack(): Boolean = false
        override fun <T : Any> goBackWithResult(key: ResultKey<T>, result: T) = Unit
        override fun closeFlow() = Unit
        override fun openLink(uri: String): OpenLinkResult {
            toast("openLink($uri)")
            return OpenLinkResult.Opened
        }
        override fun resumePendingLink(): Boolean = false

        private fun toast(text: String) = Toast.makeText(this@SduiDebugActivity, text, Toast.LENGTH_SHORT).show()
    }
}

@androidx.compose.runtime.Composable
private fun Controls(
    fixtures: List<String>,
    selected: String?,
    onSelect: (String) -> Unit,
    collapsed: Boolean,
    onCollapsedChange: (Boolean) -> Unit,
) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("SDUI preview", style = MaterialTheme.typography.headlineSmall)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            fixtures.forEach { name ->
                FilterChip(selected = name == selected, onClick = { onSelect(name) }, label = { Text(name.removeSuffix(".json")) })
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Simulate failure / kill switch", Modifier.weight(1f))
            Switch(checked = collapsed, onCheckedChange = onCollapsedChange)
        }
        HorizontalDivider()
    }
}

@androidx.compose.runtime.Composable
private fun Header(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
}

@androidx.compose.runtime.Composable
private fun Note(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
}

@androidx.compose.runtime.Composable
private fun Issues(issues: List<String>) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        HorizontalDivider()
        Text("Dropped / degraded (${issues.size})", style = MaterialTheme.typography.titleSmall)
        if (issues.isEmpty()) Text("None", style = MaterialTheme.typography.bodySmall)
        issues.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
    }
}
