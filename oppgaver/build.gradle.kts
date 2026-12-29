plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    testImplementation(libs.kotlin.test.junit5)
}

tasks.test {
    useJUnitPlatform()
    // Noen av testene leser filer utenfor modulen. Uten dette kjøres de ikke på nytt når de filene endres.
    inputs.files(rootProject.fileTree("app/src/main"), rootProject.fileTree("docs/logo")).withPathSensitivity(PathSensitivity.RELATIVE)
    // Testene deler ingen tilstand. Halvparten av kjernene er nok til at maskinen fortsatt er brukbar.
    systemProperty("junit.jupiter.execution.parallel.enabled", "true")
    systemProperty("junit.jupiter.execution.parallel.mode.default", "concurrent")
    systemProperty("junit.jupiter.execution.parallel.config.strategy", "dynamic")
    systemProperty("junit.jupiter.execution.parallel.config.dynamic.factor", "0.5")
}
