plugins {
    id("dev.kikugie.loom-back-compat")
}

data class VersionTarget(
    val fabricApi: String,
    val javaRelease: Int,
)

val targets: Map<String, VersionTarget> = mapOf(
    "1.21" to VersionTarget("0.102.0+1.21", 21),
    "1.21.1" to VersionTarget("0.116.19+1.21.1", 21),
    "1.21.2" to VersionTarget("0.106.1+1.21.2", 21),
    "1.21.3" to VersionTarget("0.114.1+1.21.3", 21),
    "1.21.4" to VersionTarget("0.119.4+1.21.4", 21),
    "1.21.5" to VersionTarget("0.128.2+1.21.5", 21),
    "1.21.6" to VersionTarget("0.128.2+1.21.6", 21),
    "1.21.7" to VersionTarget("0.129.0+1.21.7", 21),
    "1.21.8" to VersionTarget("0.136.1+1.21.8", 21),
    "1.21.9" to VersionTarget("0.134.1+1.21.9", 21),
    "1.21.10" to VersionTarget("0.138.4+1.21.10", 21),
    "1.21.11" to VersionTarget("0.141.7+1.21.11", 21),
    "26.1" to VersionTarget("0.145.1+26.1", 25),
    "26.1.1" to VersionTarget("0.145.4+26.1.1", 25),
    "26.1.2" to VersionTarget("0.155.5+26.1.2", 25),
    "26.2" to VersionTarget("0.161.2+26.2", 25),
    "26.3" to VersionTarget("0.170.0+26.3", 25),
    "26.4" to VersionTarget("0.169.4+26.4", 25),
)

val mcVersion = stonecutter.current.version
val target = targets[mcVersion]
    ?: error("Unsupported Stonecutter Minecraft version: $mcVersion")

version = "${property("mod_version")}+$mcVersion"
group = property("maven_group").toString()

base {
    archivesName.set(property("archives_base_name").toString())
}

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/")
}

dependencies {
    "minecraft"("com.mojang:minecraft:$mcVersion")
    loomx.applyMojangMappings()
    "modImplementation"("net.fabricmc:fabric-loader:${property("loader_version")}")
    "modImplementation"("net.fabricmc.fabric-api:fabric-api:${target.fabricApi}")

    "testImplementation"("org.junit.jupiter:junit-jupiter:5.14.4")
    "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
    javaLauncher.set(
        javaToolchains.launcherFor {
            languageVersion.set(JavaLanguageVersion.of(target.javaRelease))
        },
    )
}

tasks.processResources {
    val resourceProps = mapOf(
        "version" to project.version.toString(),
        "mc_version" to mcVersion,
        "java_dep" to target.javaRelease.toString(),
    )
    inputs.properties(resourceProps)
    filesMatching("fabric.mod.json") {
        expand(resourceProps)
    }
    filesMatching("vibrantblocks.mixins.json") {
        expand(resourceProps)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(target.javaRelease)
}

java {
    withSourcesJar()
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(target.javaRelease))
    }
}
