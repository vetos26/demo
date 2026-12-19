package ru.dairydelivery

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.remember
import di.AppContainer
import ui.App
import util.appContext
import java.io.File

/** Android-точка входа: инициализация окружения и корневого Compose-дерева. */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        appContext = applicationContext
        // sqlite-jdbc извлекает нативные библиотеки из JAR во временный каталог;
        // на Android java.io.tmpdir недоступен для записи — указываем cacheDir.
        System.setProperty("org.sqlite.tmpdir", cacheDir.absolutePath)
        System.setProperty("org.sqlite.lib.exportPath", File(cacheDir, "sqlite-native").apply { mkdirs() }.absolutePath)

        setContent {
            val container = remember { AppContainer() }
            App(container)
        }
    }
}
