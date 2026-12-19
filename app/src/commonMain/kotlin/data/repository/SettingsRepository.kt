package data.repository

import data.models.AppSettings
import kotlinx.serialization.json.Json
import java.io.File

/** Настройки приложения: сериализация конфигурации в JSON. */
class SettingsRepository(private val dataDir: File) {

    private val file: File = File(dataDir, "settings.json")
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun load(): AppSettings {
        return try {
            if (file.exists()) {
                json.decodeFromString(AppSettings.serializer(), file.readText(Charsets.UTF_8))
            } else {
                AppSettings()
            }
        } catch (e: Exception) {
            AppSettings()
        }
    }

    fun save(settings: AppSettings) {
        dataDir.mkdirs()
        file.writeText(json.encodeToString(AppSettings.serializer(), settings), Charsets.UTF_8)
    }
}
