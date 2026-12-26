plugins {
    id("fabric-loom") version "1.14-SNAPSHOT"
    id("maven-publish")
}

group = "app.orchestra"
version = "1.0.0"
base {
    archivesName.set("ORCHESTRA-Fabric-1.21.11")
}

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/")
}

dependencies {
    minecraft("com.mojang:minecraft:1.21.11")
    mappings(loom.officialMojangMappings())
    modImplementation("net.fabricmc:fabric-loader:0.18.1")
    modImplementation("net.fabricmc.fabric-api:fabric-api:0.141.7+1.21.11")
    modImplementation(include("org.mozilla:rhino:1.7.15")!!)
    annotationProcessor("net.fabricmc:sponge-mixin:0.16.5+mixin.0.8.7")
}

loom {
    runs {
        named("client") {
            client()
            name("ORCHESTRA Minecraft 1.21.11")
            runDir("run")
        }
    }
    mixin {
        defaultRefmapName.set("orchestra-refmap.json")
    }
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(21)
    options.compilerArgs.add("-AoutRefMapFile=${layout.buildDirectory.file("classes/java/main/orchestra-refmap.json").get().asFile}")
}

tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("fabric.mod.json") {
        expand(
            "version" to project.version,
            "loader" to "0.18.1",
            "minecraft" to "1.21.11",
            "java" to "21"
        )
    }
    filesMatching("orchestra.mixins.json") {
        expand("java" to "JAVA_21")
    }
}

tasks.jar {
    from("LICENSE") {
        rename { "${it}_${base.archivesName.get()}" }
    }
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
        }
    }
}
