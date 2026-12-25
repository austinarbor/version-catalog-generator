import io.gitlab.arturbosch.detekt.Detekt
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
  idea
  alias(libs.plugins.kotlin)
  alias(libs.plugins.kotlinSamWithReceiver)
  `java-gradle-plugin`
  `maven-publish`
  jacoco
  alias(libs.plugins.detekt)
  alias(libs.plugins.gradle.publish)
  alias(libs.plugins.shadow)
  alias(libs.plugins.asciidoctorj)
}

kotlin {
  compilerOptions {
    languageVersion.set(KotlinVersion.KOTLIN_2_3)
    apiVersion.set(KotlinVersion.KOTLIN_2_3)
  }
}

samWithReceiver { annotation("org.gradle.api.HasImplicitReceiver") }

val jacocoRuntime = configurations.create("jacocoRuntime")

val asciidoctorExtensions = configurations.register("asciidoctorExtensions")

dependencies {
  implementation(libs.maven.model)
  implementation(libs.tomlj)
  implementation(libs.kasechange)
  implementation(libs.commons.text)
  detektPlugins(libs.detekt.formatting)

  compileOnly(gradleKotlinDsl())
  compileOnly(libs.checker.qual)

  testImplementation(libs.bundles.testing)
  testImplementation(libs.bundles.mockito)
  testImplementation(gradleTestKit())
  testRuntimeOnly(libs.junitPlatformLauncher)
  jacocoRuntime(variantOf(libs.jacoco.agent) { classifier("runtime") })

  asciidoctorExtensions(libs.asciidoctor.tabbedCode)
}

jacoco { toolVersion = libs.versions.jacoco.get() }

detekt {
  buildUponDefaultConfig = true
  config.setFrom("$projectDir/config/detekt.yml")
  baseline = file("$projectDir/config/detekt-baseline.xml")
}

gradlePlugin {
  website = "https://github.com/austinarbor/version-catalog-generator"
  vcsUrl = "https://github.com/austinarbor/version-catalog-generator.git"
  plugins {
    create("generatorPlugin") {
      id = "dev.aga.gradle.version-catalog-generator"
      implementationClass = "dev.aga.gradle.versioncatalogs.VersionCatalogGeneratorPlugin"
      displayName = "Version Catalog Generator"
      description = "Automatically generate a Gradle version catalog from a Maven BOM"
      tags =
        listOf(
          "version-catalog",
          "generate",
          "bom",
          "pom",
          "dependencies",
          "dependency-management",
          "maven",
        )
    }
  }
}

publishing {
  publications {
    create<MavenPublication>("maven") {
      groupId = "${project.group}"
      artifactId = project.name
      version = "${project.version}"

      pom {
        name = "Version Catalog Generator"
        description = "Automatically generate a Gradle version catalog from a Maven BOM"
        licenses {
          license {
            name = "The Apache Software License, Version 2.0"
            url = "http://www.apache.org/licenses/LICENSE-2.0.txt"
            distribution = "repo"
          }
        }
        developers {
          developer {
            id = "austinarbor"
            name = "Austin Arbor"
            email = "aarbor989@gmail.com"
          }
        }
        scm {
          url = "https://github.com/austinarbor/version-catalog-generator"
          connection = "scm:git:git@github.com:austinarbor/version-catalog-generator.git"
        }
      }
      from(components["java"])
    }
  }
}

idea {
  module {
    isDownloadJavadoc = true
    isDownloadSources = true
  }
}

tasks {
  shadowJar {
    archiveClassifier = ""
    dependencies {
      // kasechange brings in kotlin-stdlib from transitive dependencies
      exclude(dependency("org.jetbrains.kotlin:.*"))
      exclude(dependency("org.jetbrains:annotations"))
    }
  }
  withType<Detekt>().configureEach {
    // exclude the mock classes from detekt
    exclude("dev/aga/gradle/versioncatalogs/mock/**")
  }
  test {
    systemProperty("jacocoAgent", jacocoRuntime.asPath)
    finalizedBy(jacocoTestReport) // report is always generated after tests run
    useJUnitPlatform()
  }
  jacocoTestReport {
    dependsOn(test)
    reports { xml.required = true }
  }
  asciidoctor {
    notCompatibleWithConfigurationCache("AsciidoctorTask not compatible with configuration cache")
    configurations(asciidoctorExtensions)
    attributes =
      mapOf(
        "version" to project.version,
        "revnumber" to "${project.version}",
        "rootdir" to rootDir.absolutePath,
        "author" to "Austin G. Arbor",
        "source-highlighter" to "prettify",
      )
    baseDirFollowsSourceDir()
  }
}
