package ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import di.AppContainer
import ui.navigation.Section
import ui.navigation.Sidebar
import ui.screens.CatalogScreen
import ui.screens.ClientsScreen
import ui.screens.DeliveryScreen
import ui.screens.OrdersScreen
import ui.screens.ReportsScreen
import ui.screens.SettingsScreen
import ui.screens.WarehouseScreen
import ui.theme.AppTheme

/**
 * Корневое окно приложения (общее для desktop и Android):
 * боковая навигация, переключение темы и экраны разделов.
 */
@Composable
fun App(container: AppContainer) {
    var darkTheme by remember { mutableStateOf(container.settings.darkTheme) }
    var section by remember { mutableStateOf(Section.CATALOG) }

    AppTheme(darkTheme = darkTheme) {
        Row(Modifier.fillMaxSize()) {
            Sidebar(
                current = section,
                onSelect = { section = it },
                darkTheme = darkTheme,
                onToggleTheme = {
                    darkTheme = !darkTheme
                    container.updateSettings(container.settings.copy(darkTheme = darkTheme))
                }
            )
            VerticalDivider()
            Box(Modifier.weight(1f).fillMaxHeight()) {
                when (section) {
                    Section.CATALOG -> CatalogScreen(container)
                    Section.CLIENTS -> ClientsScreen(container)
                    Section.ORDERS -> OrdersScreen(container)
                    Section.DELIVERY -> DeliveryScreen(container)
                    Section.WAREHOUSE -> WarehouseScreen(container)
                    Section.REPORTS -> ReportsScreen(container)
                    Section.SETTINGS -> SettingsScreen(container)
                }
            }
        }
    }
}
