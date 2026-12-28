// Prüfstand für das Sprachmodell auf dem Entwicklungsrechner. Nicht Teil der App und nur mit -Pkiprobe eingebunden.
plugins { alias(libs.plugins.kotlin.jvm); application }
kotlin { jvmToolchain(21); compilerOptions { freeCompilerArgs.add("-Xskip-metadata-version-check") } }
dependencies { implementation(project(":sim")); implementation(testFixtures(project(":sim"))); implementation(libs.litertlm.jvm) }
application { mainClass.set("ProbeKt"); applicationDefaultJvmArgs = listOf("-Xmx1200m") }
tasks.named<JavaExec>("run") { workingDir = rootDir; standardInput = System.`in` }
