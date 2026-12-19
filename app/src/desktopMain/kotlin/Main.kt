import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import di.AppContainer
import ui.App

/**
 * «Доставка молочной продукции» — desktop-приложение на Kotlin + Jetpack Compose.
 * Запуск: ./gradlew run
 */
fun main() = application {
    val container = remember { AppContainer() }

    Window(
        onCloseRequest = ::exitApplication,
        title = "Доставка молочной продукции",
        state = rememberWindowState(width = 1280.dp, height = 800.dp)
    ) {
        // Минимальный размер окна — 1024×640
        LaunchedEffect(Unit) {
            java.awt.Window.getWindows().forEach { it.minimumSize = java.awt.Dimension(1024, 640) }
        }
        App(container)
    }
}
