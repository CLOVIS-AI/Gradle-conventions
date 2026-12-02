package dev.opensavvy.conventions.kotlin

import opensavvy.prepared.compat.filesystem.div
import opensavvy.prepared.compat.gradle.buildKts
import opensavvy.prepared.compat.gradle.gradle
import opensavvy.prepared.compat.gradle.settingsKts
import opensavvy.prepared.runner.testballoon.preparedSuite
import opensavvy.prepared.suite.config.CoroutineTimeout
import opensavvy.prepared.suite.prepared
import org.gradle.testkit.runner.TaskOutcome
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText
import kotlin.time.Duration.Companion.minutes

val KotlinPluginsTest by preparedSuite {
	test("Initialize Gradle", CoroutineTimeout(10.minutes)) {
		gradle.settingsKts("""
				dependencyResolutionManagement {
					repositories {
						mavenCentral()
					}
				}
				rootProject.name = "test"
			""".trimIndent())

		gradle.runner()
			.withArguments("projects")
			.build()
	}

	val settings by prepared {
		gradle.settingsKts("""
				dependencyResolutionManagement {
					repositories {
						mavenCentral()
					}
				}
				rootProject.name = "test"
			""".trimIndent())
	}

	suite("Kotlin JVM plugin") {
		test("Applies org.jetbrains.kotlin.jvm and runs tests successfully via jvmTest task") {
			settings()

			gradle.rootProject.buildKts("""
				plugins {
					id("dev.opensavvy.conventions.kotlin.jvm")
					`maven-publish`
					id("org.jetbrains.dokka")
				}

				dependencies {
					testImplementation(kotlin("test"))
				}
			""".trimIndent())

			val srcDir = gradle.dir() / "src/main/kotlin"
			srcDir.createDirectories()
			(srcDir / "Main.kt").writeText("""
				package test

				fun add(a: Int, b: Int): Int = a + b
			""".trimIndent())

			val testDir = gradle.dir() / "src/test/kotlin"
			testDir.createDirectories()
			(testDir / "MainTest.kt").writeText("""
				package test

				import kotlin.test.Test
				import kotlin.test.assertEquals

				class MainTest {
					@Test
					fun testAdd() {
						assertEquals(3, add(1, 2))
					}
				}
			""".trimIndent())

			(gradle.dir() / "README.md").writeText("# Test Module")

			val result = gradle.runner()
				.withPluginClasspath()
				.withArguments("jvmTest", "sourcesJar", "generatePomFileForLibraryPublication", "-PcoroutinesDebugAgent=false")
				.build()

			check("BUILD SUCCESSFUL" in result.output)
		}
	}

	suite("Kotlin Base plugin") {
		test("Applies org.jetbrains.kotlin.multiplatform and runs tests successfully") {
			settings()

			gradle.rootProject.buildKts("""
				plugins {
					id("dev.opensavvy.conventions.kotlin.base")
				}

				kotlin {
					jvm()

					sourceSets {
						commonTest.dependencies {
							implementation(kotlin("test"))
						}
					}
				}
			""".trimIndent())

			val srcDir = gradle.dir() / "src/commonMain/kotlin"
			srcDir.createDirectories()
			(srcDir / "Main.kt").writeText("""
				package test

				fun add(a: Int, b: Int): Int = a + b
			""".trimIndent())

			val testDir = gradle.dir() / "src/commonTest/kotlin"
			testDir.createDirectories()
			(testDir / "MainTest.kt").writeText("""
				package test

				import kotlin.test.Test
				import kotlin.test.assertEquals

				class MainTest {
					@Test
					fun testAdd() {
						assertEquals(3, add(1, 2))
					}
				}
			""".trimIndent())

			val result = gradle.runner()
				.withPluginClasspath()
				.withArguments("jvmTest", "-PcoroutinesDebugAgent=false")
				.build()

			check("BUILD SUCCESSFUL" in result.output)
		}
	}

	suite("Multi-project jvmTest execution") {
		test("Runs both JVM and Multiplatform test suites with ./gradlew jvmTest") {
			gradle.settingsKts("""
				dependencyResolutionManagement {
					repositories {
						mavenCentral()
					}
				}
				rootProject.name = "test"
				include(":jvm-project")
				include(":mpp-project")
			""".trimIndent())

			val jvmProjectDir = gradle.dir() / "jvm-project"
			jvmProjectDir.createDirectories()
			(jvmProjectDir / "build.gradle.kts").writeText("""
				plugins {
					id("dev.opensavvy.conventions.kotlin.jvm")
				}

				dependencies {
					testImplementation(kotlin("test"))
				}
			""".trimIndent())

			val jvmTestDir = jvmProjectDir / "src/test/kotlin"
			jvmTestDir.createDirectories()
			(jvmTestDir / "JvmTest.kt").writeText("""
				package test.jvm

				import kotlin.test.Test
				import kotlin.test.assertEquals

				class JvmTest {
					@Test
					fun testJvm() {
						assertEquals(2, 1 + 1)
					}
				}
			""".trimIndent())

			val mppProjectDir = gradle.dir() / "mpp-project"
			mppProjectDir.createDirectories()
			(mppProjectDir / "build.gradle.kts").writeText("""
				plugins {
					id("dev.opensavvy.conventions.kotlin.base")
				}

				kotlin {
					jvm()

					sourceSets {
						commonTest.dependencies {
							implementation(kotlin("test"))
						}
					}
				}
			""".trimIndent())

			val mppTestDir = mppProjectDir / "src/commonTest/kotlin"
			mppTestDir.createDirectories()
			(mppTestDir / "MppTest.kt").writeText("""
				package test.mpp

				import kotlin.test.Test
				import kotlin.test.assertEquals

				class MppTest {
					@Test
					fun testMpp() {
						assertEquals(4, 2 + 2)
					}
				}
			""".trimIndent())

			val result = gradle.runner()
				.withPluginClasspath()
				.withArguments("jvmTest", "-PcoroutinesDebugAgent=false")
				.build()

			check("BUILD SUCCESSFUL" in result.output)
			check(result.task(":jvm-project:jvmTest")?.outcome == TaskOutcome.SUCCESS)
			check(result.task(":jvm-project:test")?.outcome == TaskOutcome.SUCCESS)
			check(result.task(":mpp-project:jvmTest")?.outcome == TaskOutcome.SUCCESS)
		}
	}
}
