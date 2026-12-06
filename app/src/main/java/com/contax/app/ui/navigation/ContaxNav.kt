package com.contax.app.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.contax.app.MainViewModel
import com.contax.app.R
import com.contax.app.ui.backup.BackupScreen
import com.contax.app.ui.common.UpdateDialog
import com.contax.app.ui.contacts.ContactDetailScreen
import com.contax.app.ui.contacts.ContactEditScreen
import com.contax.app.ui.contacts.ContactsScreen
import com.contax.app.ui.lock.LockScreen
import com.contax.app.ui.settings.SettingsScreen
import com.contax.app.ui.theme.StatusBarStyle
import com.contax.app.ui.theme.isAppDark
import com.contax.app.ui.tools.ToolsScreen

data class TabItem(val route: String, val labelRes: Int, val icon: ImageVector)

private val tabs = listOf(
    TabItem("contacts", R.string.tab_contacts, Icons.Rounded.People),
    TabItem("backup", R.string.tab_backup, Icons.Rounded.CloudSync),
    TabItem("tools", R.string.tab_tools, Icons.Rounded.AutoFixHigh),
    TabItem("settings", R.string.tab_settings, Icons.Rounded.Settings)
)

@Composable
fun ContaxAppRoot(vm: MainViewModel) {
    val locked by vm.locked.collectAsState()
    if (locked) {
        LockScreen(vm)
        // پس‌زمینهٔ قفل روشن/ملایم است → در تم روشن آیکون‌های تیره (تم تاریک داخل StatusBarStyle handled می‌شود)
        StatusBarStyle(lightIcons = false)
        return
    }

    val nav = rememberNavController()
    val back by nav.currentBackStackEntryAsState()
    val route = back?.destination?.route ?: "contacts"

    // فقط صفحهٔ مخاطبین سربرگ نرم روشن دارد؛ بقیهٔ صفحات سربرگ موجی دارند که پشت
    // نوار وضعیت می‌رود → آیکون‌های نوار وضعید باید سفید باشند
    StatusBarStyle(lightIcons = route != "contacts")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        // insetها توسط خود صفحات (داخل سربرگ) و نوار پایین مدیریت می‌شوند تا گرادیان پشت نوار وضعیت برود
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            FloatingBottomBar(route = route, onSelect = { tab ->
                nav.navigate(tab.route) {
                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            })
        }
    ) { pad ->
        NavHost(
            navController = nav,
            startDestination = "contacts",
            modifier = Modifier.padding(pad)
        ) {
            composable("contacts") {
                ContactsScreen(
                    onOpen = { nav.navigate("detail/$it") },
                    onAdd = { nav.navigate("edit") }
                )
            }
            composable("detail/{id}") { entry ->
                val id = entry.arguments?.getString("id")?.toLongOrNull() ?: 0L
                ContactDetailScreen(
                    contactId = id,
                    onEdit = { nav.navigate("edit/$it") },
                    onBack = { nav.popBackStack() }
                )
            }
            composable("edit") {
                ContactEditScreen(contactId = null, onDone = { nav.popBackStack() })
            }
            composable("edit/{id}") { entry ->
                val id = entry.arguments?.getString("id")?.toLongOrNull()
                ContactEditScreen(contactId = id, onDone = { nav.popBackStack() })
            }
            composable("backup") { BackupScreen() }
            composable("tools") { ToolsScreen() }
            composable("settings") { SettingsScreen(vm) }
        }
    }

    // ── پاپ‌آپ خودکار نسخه جدید (هر وقت Release جدید در گیت‌هاب باشد) ──
    val updateInfo by vm.updateInfo.collectAsState()
    val updateDialogVisible by vm.updateDialogVisible.collectAsState()
    if (updateDialogVisible && updateInfo != null) {
        UpdateDialog(
            info = updateInfo!!,
            onDismiss = { vm.dismissUpdateDialog() }
        )
    }
}

/**
 * نوار پایین شناور: کارت گرد سفید با سایهٔ نرم که کمی بالاتر از لبهٔ صفحه می‌نشیند؛
 * تب فعال یک پیل استوانه‌ای روشن پشت خود دارد و رنگ/وزن بولد می‌گیرد.
 */
@Composable
private fun FloatingBottomBar(route: String, onSelect: (TabItem) -> Unit) {
    val dark = isAppDark()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        shape = RoundedCornerShape(28.dp),
        color = if (dark) Color(0xFF1B2036) else Color.White,
        shadowElevation = 14.dp,
        border = if (dark) BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            tabs.forEach { tab ->
                val selected = route == tab.route ||
                    (tab.route == "contacts" && (route.startsWith("detail") || route.startsWith("edit")))
                val contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                val pill = if (selected) {
                    if (dark) Color.White.copy(alpha = 0.12f) else Color(0xFFE6ECFF)
                } else Color.Transparent
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(pill)
                        .clickable { onSelect(tab) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(tab.icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(24.dp))
                    Text(
                        stringResource(tab.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
