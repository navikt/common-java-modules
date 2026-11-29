plugins {
    id("nav.common-root")
    alias(libs.plugins.versions)
    alias(libs.plugins.spotless)
}

repositories {
    // Spotless resolves formatter artifacts in the root project via detached configurations.
    mavenCentral()
}

spotless {
    java {
        target("*/src/*/java/**/*.java")
        palantirJavaFormat()
        forbidWildcardImports()
        trimTrailingWhitespace()
        endWithNewline()
    }

    kotlin {
        target("build-logic/src/**/*.kt")
        ktlint()
    }

    kotlinGradle {
        target(
            "*.gradle.kts",
            "*/build.gradle.kts",
            "build-logic/settings.gradle.kts",
            "scripts/publish-artifacts/*.gradle.kts",
        )
        ktlint()
    }
}
