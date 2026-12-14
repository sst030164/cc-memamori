import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Android に依存しない判定ロジック（距離計算・平滑化・停止判定）。
// JVM だけで単体テストできるように app から分けている。
plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    testImplementation(libs.junit)
}
