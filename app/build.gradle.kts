import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

val appVersionName = providers.gradleProperty("appVersionName").orElse("0.1.1-beta-windows").get()
val appPackageVersion = providers.gradleProperty("appPackageVersion").orElse("0.1.1").get()

group = "nl.agendaplus"
version = appVersionName

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.okhttp)
    implementation(libs.logging.interceptor)
    implementation(libs.retrofit)
    implementation(libs.converter.moshi)
    implementation(libs.moshi.kotlin)
    implementation(libs.org.json)
    implementation(libs.sqlite.jdbc)

    // Ingebouwde Chromium-browser (JCEF) voor de in-app login- en studiewijzerpagina's.
    implementation(libs.jcefmaven)
    implementation(libs.jcef.natives.windows.amd64)
}

compose.desktop {
    application {
        mainClass = "com.example.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Exe, TargetFormat.Msi)
            // Neem de complete Java-runtime mee, zodat de app werkt zonder aparte Java-installatie.
            includeAllModules = true
            packageName = "Agenda+"
            packageVersion = appPackageVersion
            description = "Agenda+ — Magister-app voor Windows"
            vendor = "Agenda+"
            windows {
                iconFile.set(project.file("src/main/resources/icons/agendaplus.ico"))
                menuGroup = "Agenda+"
                shortcut = true
                dirChooser = true
                upgradeUuid = "7d1e4a0c-3b2e-4f5a-9c6d-2a8b0e1f4c77"
            }
        }
    }
}
