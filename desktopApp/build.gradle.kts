import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":shared"))

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
    // Заголовок окна — подпись интерфейса, значит берётся из composeResources.
    implementation(libs.compose.components.resources)
}

compose.desktop {
    application {
        mainClass = "ru.omgtu.kolokhmatov.rapcatalog.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "ru.omgtu.kolokhmatov.rapcatalog"
            packageVersion = "1.0.0"
            // Урезанный JRE дистрибутива собирается без модулей, которых нет в
            // списке: без java.net.http Ktor падал при первом запросе. Список —
            // из ./gradlew :desktopApp:suggestRuntimeModules.
            modules("java.instrument", "java.management", "java.net.http", "jdk.unsupported")
        }
    }
}

// Задача run создаётся плагином Compose уже после разбора скрипта,
// поэтому настраиваем её через withType, а не по имени.
tasks.withType<JavaExec>().configureEach {
    if (name != "run") return@configureEach
    // Проверить вторую локаль, не трогая язык всей системы:
    //   ./gradlew :desktopApp:run -Plocale=en
    //
    // Дописываем в doFirst, а не сразу: плагин Compose подставляет свой
    // -Duser.language уже после разбора скрипта и наш аргумент бы затёр.
    // У JVM выигрывает последний -D с тем же ключом.
    val locale = providers.gradleProperty("locale").orNull
    if (locale != null) {
        doFirst { jvmArgs("-Duser.language=$locale", "-Duser.country=") }
    }
    // Запуск с чистого листа, не трогая сохранённое в каталоге пользователя:
    //   ./gradlew :desktopApp:run -PdataDir=/tmp/rap-catalog
    val dataDir = providers.gradleProperty("dataDir").orNull
    if (dataDir != null) {
        doFirst { jvmArgs("-Drapcatalog.dataDir=$dataDir") }
    }
}