// Корневой проект: объявляет версии плагинов и псевдоним `run` -> `:app:run`,
// чтобы приложение запускалось из корня командой ./gradlew run
plugins {
    kotlin("multiplatform") version "2.0.21" apply false
    kotlin("plugin.serialization") version "2.0.21" apply false
    id("org.jetbrains.compose") version "1.7.3" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
    id("com.android.application") version "8.7.3" apply false
}

tasks.register("run") {
    group = "application"
    description = "Запуск приложения «Доставка молочной продукции»"
    dependsOn(":app:run")
}
