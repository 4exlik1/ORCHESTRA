import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.jvm.toolchain.JavaLanguageVersion
import java.util.zip.ZipFile

plugins {
    id("dev.kikugie.loom-back-compat")
    id("maven-publish")
}

val launcherPackage = groovy.json.JsonSlurper().parse(rootProject.file("../package.json")) as Map<*, *>
version = launcherPackage["version"] as String
group = sc.properties["mod.group"]
base.archivesName.set("${sc.properties["mod.archives_name"]}-${sc.current.version}")

val minecraftVersion = sc.current.version
val javaVersion = if (sc.current.parsed >= "26.1") 25 else 21
val runtimeJarTask = if (sc.current.parsed >= "26.1") "jar" else "remapJar"

repositories {
    mavenCentral()
}

dependencies {
    minecraft("com.mojang:minecraft:${sc.current.version}")
    if (sc.current.parsed < "26.1") {
        loomx.applyMojangMappings()
    }

    if (sc.current.parsed >= "26.1") {
        // Minecraft 26.1+ is unobfuscated and uses standard Java dependency configurations.
        implementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")
        implementation("net.fabricmc.fabric-api:fabric-api:${sc.properties["deps.fabric_api"]}")
        include(implementation("org.mozilla:rhino:1.7.15")!!)
    } else {
        modImplementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")
        modImplementation("net.fabricmc.fabric-api:fabric-api:${sc.properties["deps.fabric_api"]}")
        modImplementation(include("org.mozilla:rhino:1.7.15")!!)
    }
}

if (sc.current.parsed < "26.1") {
    loom {
        mixin {
            useLegacyMixinAp = true
            defaultRefmapName = "orchestra-refmap.json"
        }
    }
}

tasks.processResources {
    val metadata = mapOf(
        "version" to project.version.toString(),
        "minecraft" to sc.properties["mod.mc_compat"],
        "loader" to sc.properties["mod.loader_min"],
        "java" to javaVersion.toString()
    )
    inputs.properties(metadata)
    filesMatching("fabric.mod.json") { expand(metadata) }
    filesMatching("orchestra.mixins.json") {
        expand(mapOf("java" to "JAVA_$javaVersion"))
    }
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(javaVersion))
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(javaVersion)
}

tasks.register("verifyClientJar") {
    dependsOn(tasks.named(runtimeJarTask))
    doLast {
        val archiveTask = tasks.named(runtimeJarTask).get()
        val archive = archiveTask.outputs.files.singleFile
        if (!archive.isFile) {
            throw GradleException("ORCHESTRA runtime JAR was not produced: $archive")
        }
        ZipFile(archive).use { zip ->
            val requiredEntries = mutableListOf("app/orchestra/client/mixin/TitleScreenMixin.class")
            if (sc.current.parsed < "26.1") requiredEntries.add("orchestra-refmap.json")
            requiredEntries.forEach { entry ->
                if (zip.getEntry(entry) == null) {
                    throw GradleException("ORCHESTRA runtime JAR is missing $entry")
                }
            }
        }
        println("Verified ORCHESTRA runtime JAR for Minecraft $minecraftVersion")
    }
}

tasks.named("build") {
    finalizedBy("verifyClientJar")
}
