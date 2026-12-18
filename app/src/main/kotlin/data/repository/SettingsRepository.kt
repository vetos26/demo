package data.repository

import data.models.AppSettings
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path

/** Настройки приложения: сериализация конфигурации в JSON. */
class SettingsRepository(private val dataDir: Path) {

    private val file: Path = dataDir.resolve("settings.json")
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun load(): AppSettings {
        return try {
            if (Files.exists(file)) {
                json.decodeFromString(AppSettings.serializer(), Files.readString(file))
            } else {
                AppSettings()
            }
        } catch (e: Exception) {
            AppSettings()
        }
    }

    fun save(settings: AppSettings) {
        Files.createDirectories(dataDir)
        Files.writeString(file, json.encodeToString(AppSettings.serializer(), settings))
    }
}
