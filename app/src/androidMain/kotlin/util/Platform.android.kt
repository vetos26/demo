package util

import android.content.Context
import java.io.File

/** Контекст приложения; инициализируется в MainActivity до создания AppContainer. */
lateinit var appContext: Context

/** Android: каталог данных во внутреннем хранилище приложения. */
actual fun appDataDir(): File =
    File(appContext.filesDir, ".dairy-delivery").apply { mkdirs() }

/**
 * Android: сохранение без системного диалога — в папку экспорта приложения
 * (доступна пользователю через «Файлы», раздел Android/data).
 */
actual object FileDialogs {

    actual fun saveFile(title: String, defaultName: String): File? = try {
        val dir = File(appContext.getExternalFilesDir(null), "exports").apply { mkdirs() }
        File(dir, defaultName)
    } catch (e: Exception) {
        null
    }
}

/** Android: системная печать недоступна — возвращаем false. */
actual object PrintUtil {

    actual fun printText(title: String, lines: List<String>): Boolean = false
}
