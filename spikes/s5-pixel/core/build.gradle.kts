plugins { id("org.jetbrains.kotlin.jvm") }
kotlin { jvmToolchain(17) }
dependencies { testImplementation(kotlin("test")) }
tasks.test {
    useJUnitPlatform()
    systemProperty("gallery.out", rootProject.file("../../docs/checks/s5-pixel").absolutePath)
    systemProperty("java.awt.headless", "true")
    outputs.upToDateWhen { false }
    testLogging { events("passed", "failed"); showStandardStreams = true }
}
