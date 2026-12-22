plugins {
    id("java")
    id("application")
}

val mcVersion = providers.gradleProperty("mc-version").get()
println("Minecraft version: $mcVersion (change it with \"-Pmc-version=<version>\")")
val serverJar = ServerJar.download(mcVersion, projectDir.toPath().resolve("server-jars"))
println("Server jar: $serverJar")

application {
    mainClass = "io.github.silicatyt.bspd.Main"
}

group = "org.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    implementation("com.google.code.gson:gson:2.13.2")
    implementation(zipTree(serverJar).matching {
        include("META-INF/**/*.jar")
    })

    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}
