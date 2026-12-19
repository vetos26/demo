package util

import java.io.File

/** Экспорт таблиц в CSV (разделитель «;», BOM для корректного открытия в Excel). */
object CsvExport {

    fun write(file: File, headers: List<String>, rows: List<List<String>>) {
        val sb = StringBuilder("\uFEFF")
        sb.appendLine(headers.joinToString(";") { escape(it) })
        rows.forEach { row -> sb.appendLine(row.joinToString(";") { escape(it) }) }
        file.writeText(sb.toString(), Charsets.UTF_8)
    }

    private fun escape(value: String): String =
        if (value.contains(';') || value.contains('"') || value.contains('\n')) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
}
