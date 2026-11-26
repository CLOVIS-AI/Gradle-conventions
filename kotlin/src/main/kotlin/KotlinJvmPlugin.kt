package dev.opensavvy.conventions.kotlin

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.create
import org.gradle.kotlin.dsl.get
import org.jetbrains.dokka.gradle.DokkaExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

class KotlinJvmPlugin : Plugin<Project> {

	override fun apply(target: Project) {
		target.pluginManager.apply("org.jetbrains.kotlin.jvm")

		configurePowerAssert(target)
		configureTestTasks(target)

		target.extensions.configure<KotlinJvmProjectExtension> {
			compilerOptions {
				configureCompilerOptions()
			}
		}

		target.extensions.configure<JavaPluginExtension> {
			withSourcesJar()
		}

		target.pluginManager.withPlugin("maven-publish") {
			target.extensions.configure<PublishingExtension> {
				publications {
					create<MavenPublication>("library") {
						from(target.components["java"])
					}
				}
			}
		}

		target.pluginManager.withPlugin("org.jetbrains.dokka") {
			target.extensions.configure<DokkaExtension> {
				dokkaSourceSets.configureEach {
					includes.from("README.md")
				}
			}
		}

		target.tasks.register("jvmTest") {
			group = "verification"
			description = "Runs the unit tests using the same task name as Kotlin Multiplatform to ensure a global ./gradlew jvmTest also runs these tests."

			dependsOn("test")
		}
	}
}
