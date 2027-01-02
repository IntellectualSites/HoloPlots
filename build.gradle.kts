import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar

plugins {
    java
    `java-library`

    alias(libs.plugins.pluginyml)
    alias(libs.plugins.shadow)
    alias(libs.plugins.minotaur)
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

tasks {
    compileJava.configure {
        options.release.set(21)
    }

    withType<AbstractArchiveTask>().configureEach {
        isPreserveFileTimestamps = false
        isReproducibleFileOrder = true
    }
}


configurations.all {
    attributes.attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 21)
}

version = "8.0.1-SNAPSHOT"

repositories {
    mavenCentral()
    maven { url = uri("https://repo.papermc.io/repository/maven-public/") }
    maven { url = uri("https://repo.codemc.io/repository/maven-public/") }
    maven { url = uri("https://maven.enginehub.org/repo/") }
    maven {
        url = uri("https://jitpack.io")
        content {
            includeGroup(libs.decentholograms.get().group)
            includeGroup(libs.cmi.get().group)
        }
    }
    maven {
        url = uri("https://repo.fancyinnovations.com/releases")
        content {
            includeGroup(libs.fancyholograms.get().group)
        }
    }
}

dependencies {
    compileOnly(libs.plotsquaredBukkit)
    compileOnly(libs.paper)
    compileOnly(libs.decentholograms)
    compileOnly(libs.fancyholograms)
    compileOnly(libs.cmi) { isTransitive = false }
    compileOnly(libs.cmilib) { isTransitive = false }
    compileOnly(libs.worldedit)
    implementation(libs.paperlib)
    implementation(libs.bstatsBukkit)
    implementation(libs.bstatsBase)
}

bukkit {
    name = "HoloPlots"
    main = "com.plotsquared.holoplots.HoloPlotsPlugin"
    authors = listOf("Empire92", "NotMyFault", "dordsor21")
    apiVersion = "1.19"
    description = "Holographic Plot signs"
    version = rootProject.version.toString()
    depend = listOf("PlotSquared")
    softDepend = listOf("DecentHolograms", "FancyHolograms", "CMI")
    website = "https://modrinth.com/plugin/holoplots"
}

tasks.named<ShadowJar>("shadowJar") {
    archiveClassifier.set(null as String?)
    relocate("org.bstats", "com.plotsquared.holoplots.metrics")
    relocate("net.kyori.adventure", "com.plotsquared.core.configuration.adventure")
    relocate("net.kyori.options", "com.plotsquared.core.configuration.options")
    relocate("io.papermc.lib", "com.plotsquared.holoplots.paperlib")
    minimize()
}

tasks.named("build").configure {
    dependsOn("shadowJar")
}

val supportedVersions = listOf("1.20.1", "1.20.2", "1.21.11", "26.1.2", "26.2", "26.3", "26.4", "26.4.1")

modrinth {
    token.set(System.getenv("MODRINTH_TOKEN"))
    projectId.set("holoplots")
    versionName.set("${project.version}")
    versionNumber.set("${project.version}")
    versionType.set("release")
    uploadFile.set(file("build/libs/${rootProject.name}-${project.version}.jar"))
    gameVersions.addAll(supportedVersions)
    loaders.addAll(listOf("paper", "spigot"))
    syncBodyFrom.set(rootProject.file("README.md").readText())
    changelog.set(System.getenv("RELEASE_CHANGELOG")
            ?: "The changelog is available on GitHub: https://github.com/IntellectualSites/HoloPlots/releases/tag/${project.version}")
}
