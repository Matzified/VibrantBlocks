plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "26.4"

tasks.register("chiseledBuild") {
    group = "project"
    description = "Builds VibrantBlocks across every Stonecutter Minecraft version (1.21-26.4)."
    dependsOn(stonecutter.tasks.names("build").map { it.values })
}

tasks.register("chiseledTest") {
    group = "project"
    description = "Runs the headless JUnit suite across every Stonecutter Minecraft version (1.21-26.4)."
    dependsOn(stonecutter.tasks.names("test").map { it.values })
}
