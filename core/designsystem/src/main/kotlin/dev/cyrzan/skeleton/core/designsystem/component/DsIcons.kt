package dev.cyrzan.skeleton.core.designsystem.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Icons addressable by name – for content that comes from outside the app (e.g. server-driven UI).
 * The names are a contract with the backend: add new ones, never rename.
 */
object DsIcons {

    private val byName: Map<String, ImageVector> = mapOf(
        "info" to Icons.Filled.Info,
        "warning" to Icons.Filled.Warning,
        "success" to Icons.Filled.CheckCircle,
        "star" to Icons.Filled.Star,
        "home" to Icons.Filled.Home,
        "search" to Icons.Filled.Search,
        "settings" to Icons.Filled.Settings,
        "person" to Icons.Filled.Person,
        "phone" to Icons.Filled.Phone,
        "email" to Icons.Filled.Email,
        "cart" to Icons.Filled.ShoppingCart,
        "favorite" to Icons.Filled.Favorite,
        "notifications" to Icons.Filled.Notifications,
        "location" to Icons.Filled.LocationOn,
        "lock" to Icons.Filled.Lock,
        "share" to Icons.Filled.Share,
    )

    /** `null` for names this app version does not know – don't draw anything then. */
    fun named(name: String?): ImageVector? = name?.let(byName::get)
}
