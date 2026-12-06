plugins {
    id("fabric-loom") version "1.17.21"
    `java-library`
}

group = "net.anubis"
version = "1.0.0"
base {
    archivesName.set("anubis")
}

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/")
}

dependencies {
    minecraft("com.mojang:minecraft:1.21.11")
    mappings("net.fabricmc:yarn:1.21.11+build.6:v2")

    modImplementation("net.fabricmc:fabric-loader:0.20.1")
    modImplementation("net.fabricmc.fabric-api:fabric-api:0.141.6+1.21.11")

    implementation(files("libs/imgui-java-binding-1.90.0.jar", "libs/imgui-java-lwjgl3-1.90.0.jar"))
    runtimeOnly(files("libs/imgui-java-natives-linux-1.90.0.jar", "libs/imgui-java-natives-macos-1.90.0.jar", "libs/imgui-java-natives-windows-1.90.0.jar"))
    modCompileOnly(files("libs/litematica-fabric-1.21.11-0.26.17.jar", "libs/malilib-fabric-1.21.11-0.27.21.jar"))
    compileOnly("io.github.llamalad7:mixinextras-fabric:0.5.5")

    implementation("net.java.dev.jna:jna:5.17.0")
    implementation("net.java.dev.jna:jna-platform:5.17.0")
}

loom {
    accessWidenerPath.set(file("src/main/resources/anubis.accesswidener"))
    mixin {
        useLegacyMixinAp.set(true)
        defaultRefmapName.set("anubis.refmap.json")
    }
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

tasks.processResources {
    from("LICENSE")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(21)
}
