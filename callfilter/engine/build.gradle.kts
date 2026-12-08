plugins {
    kotlin("jvm") version "2.0.21"
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
tasks.withType<JavaCompile> { options.release.set(17) }
dependencies {
    testImplementation(kotlin("test"))
}
tasks.test { useJUnitPlatform() }
