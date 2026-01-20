plugins {
    id("java")
    id("org.jetbrains.intellij.platform") version "2.2.1"
}

group = "ru.payday"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()

    intellijPlatform {
        defaultRepositories()
        jetbrainsRuntime()
    }
}

dependencies {
    intellijPlatform {
        intellijIdeaUltimate("2025.3.1.1")

        jetbrainsRuntime()

        bundledPlugins(listOf(
            "com.intellij.java",
            "org.intellij.plugins.markdown",
            "idea.plugin.protoeditor"
        ))

        // Install non-bundled plugins from marketplace
        plugin("org.jetbrains.plugins.go", "253.29346.240")
        plugin("com.jetbrains.php", "253.29346.240")

        pluginVerifier()
    }

    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}


tasks {
    patchPluginXml {
        sinceBuild.set("253")
        untilBuild.set("999.*")
    }

    test {
        useJUnitPlatform()
    }

    buildSearchableOptions {
        enabled = false
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}
