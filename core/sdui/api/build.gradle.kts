// The only SDUI module hosts (feature:*:impl) depend on. Opaque on purpose: no components, no actions,
// no Hilt and no design system here – adding a component or an action in :core:sdui:impl must not
// recompile the screens that host slots.
plugins {
    alias(libs.plugins.skeleton.android.library)
    alias(libs.plugins.skeleton.android.compose)
}

dependencies {
    // Part of the public surface: LazyListScope, Modifier, @Composable, StateFlow, CoroutineScope.
    api(libs.androidx.compose.foundation)
    api(libs.kotlinx.coroutines.core)
}
