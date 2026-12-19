package util

import java.awt.Desktop
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

/** Desktop: каталог данных в домашней директории пользователя. */
actual fun appDataDir(): File =
    File(System.getProperty("user.home"), ".dairy-delivery").apply { mkdirs() }

/** Системный диалог сохранения файла (AWT). */
actual object FileDialogs {

    actual fun saveFile(title: String, defaultName: String): File? = try {
        val dialog = FileDialog(null as Frame?, title, FileDialog.SAVE)
        dialog.file = defaultName
        dialog.isVisible = true
        val name = dialog.file ?: return null
        val dir = dialog.directory ?: return null
        File(dir, name)
    } catch (e: Exception) {
        null
    }
}

/** Печать документа через системный диалог печати (Desktop API). */
actual object PrintUtil {

    /** Печатает текстовый документ; true — если печать запущена. */
    actual fun printText(title: String, lines: List<String>): Boolean = try {
        val file = File.createTempFile("dairy-delivery-", ".txt")
        file.deleteOnExit()
        file.writeText("$title\n${"-".repeat(40)}\n" + lines.joinToString("\n") + "\n", Charsets.UTF_8)
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.PRINT)) {
            Desktop.getDesktop().print(file)
            true
        } else {
            false
        }
    } catch (e: Exception) {
        false
    }
}
