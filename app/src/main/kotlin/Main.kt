import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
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
 * «Доставка молочной продукции» — desktop-приложение на Kotlin + Jetpack Compose.
 * Запуск: ./gradlew run
 */
fun main() = application {
    val container = remember { AppContainer() }
    var darkTheme by remember { mutableStateOf(container.settings.darkTheme) }
    var section by remember { mutableStateOf(Section.CATALOG) }

    Window(
        onCloseRequest = ::exitApplication,
        title = "Доставка молочной продукции",
        state = rememberWindowState(width = 1280.dp, height = 800.dp)
    ) {
        // Минимальный размер окна — 1024×640
        LaunchedEffect(Unit) {
            java.awt.Window.getWindows().forEach { it.minimumSize = java.awt.Dimension(1024, 640) }
        }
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
}
