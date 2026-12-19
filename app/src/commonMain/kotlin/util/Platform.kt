package util

import java.io.File

/**
 * Платформенный слой: каталог данных, системный диалог сохранения и печать.
 * Desktop — AWT, Android — каталоги приложения.
 */

/** Каталог данных приложения (создаётся при необходимости). */
expect fun appDataDir(): File

/** Системный диалог сохранения файла; null — если пользователь отменил операцию. */
expect object FileDialogs {
    fun saveFile(title: String, defaultName: String): File?
}

/** Печать документа; true — если печать запущена. */
expect object PrintUtil {
    fun printText(title: String, lines: List<String>): Boolean
}
