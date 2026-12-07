import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)

    alias(libs.plugins.ksp) // agregar
    alias(libs.plugins.room) // aplicar aqui el alias del plugin
    jacoco // reporte de cobertura de la logica
}

// bloque obligatorio para el plugin de room
room {
    schemaDirectory("$projectDir/schemas")
}

// prioridad del token de mapbox: archivo local, entorno, gradle
val mapboxAccessToken: String = run {
    val props = Properties()
    val archivo = rootProject.file("local.properties")
    if (archivo.exists()) archivo.inputStream().use { props.load(it) }
    props.getProperty("MAPBOX_ACCESS_TOKEN")
        ?: System.getenv("MAPBOX_ACCESS_TOKEN")
        ?: providers.gradleProperty("MAPBOX_ACCESS_TOKEN").orNull
        ?: ""
}

android {
    namespace = "com.example.smartvolt"
    compileSdk {
        version = release(37)
    }
    defaultConfig {
        applicationId = "com.example.smartvolt"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // mapbox lee automaticamente el recurso @string/mapbox_access_token
        resValue("string", "mapbox_access_token", mapboxAccessToken)
    }

    buildTypes {
        debug {
            resValue("string", "smartvolt_api_url",
                providers.gradleProperty("SMARTVOLT_API_URL").orElse("http://10.0.2.2:8080/").get())
            // jacoco: mide que parte del codigo recorren los tests unitarios
            enableUnitTestCoverage = true
        }
        release {
            resValue("string", "smartvolt_api_url",
                providers.gradleProperty("SMARTVOLT_API_URL").orElse("https://smartvolt-backend-production.up.railway.app/").get())
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        resValues = true
    }
}

dependencies {
    implementation(libs.room.runtime)
    implementation(libs.room.ktx) // soporte para corrutinas y flow con room
    ksp(libs.room.compiler)       // procesador de anotaciones usando ksp
    // viewmodel para compose
    implementation(libs.compose.viewmodel) // permite usar 'viewmodel()' en compose
    // iconos extendidos de material
    implementation(libs.compose.icons.extended)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.room.testing) // probar migraciones de room
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.navigation.compose)
    // gps del usuario (.await() sobre las task de google play services)
    implementation(libs.play.services.location)
    implementation(libs.kotlinx.coroutines.play.services)
    // retrofit: envio de marcas al servidor (api rest), como en la clase del 27-11
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    // librerias nativas alineadas a 16 kb
    implementation(libs.mapbox.maps)
    implementation(libs.mapbox.maps.compose)
}

// reporte de cobertura de la logica
val exclusionesCobertura = listOf(
    "**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/Manifest*.*",
    "**/ui/screen/**", "**/ui/component/**", "**/ui/theme/**", "**/navigation/**",
    "**/MainActivity*", "**/ComposableSingletons*",
    "**/*_Impl*", "**/AppDatabase*"
)

tasks.register<JacocoReport>("reporteCobertura") {
    group = "verification"
    description = "Corre los tests unitarios y genera el informe de cobertura con Jacoco"
    dependsOn("testDebugUnitTest")

    classDirectories.setFrom(
        fileTree(layout.buildDirectory.dir("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes")) {
            exclude(exclusionesCobertura)
        }
    )
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(
        layout.buildDirectory.file("outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec")
    )
    reports {
        html.required.set(true)
        xml.required.set(true)
    }
}
