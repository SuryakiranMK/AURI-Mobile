@file:Suppress("UnstableApiUsage")

import com.android.build.api.instrumentation.AsmClassVisitorFactory
import com.android.build.api.instrumentation.ClassContext
import com.android.build.api.instrumentation.ClassData
import com.android.build.api.instrumentation.FramesComputationMode
import com.android.build.api.instrumentation.InstrumentationParameters
import com.android.build.api.instrumentation.InstrumentationScope
import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.LocalState
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.testing.Test
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JavaToolchainService
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.File
import java.util.Locale
import java.util.zip.ZipFile
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult

@CacheableTask
abstract class GenerateAndroidStringsTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val catalogDirectory: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val kotlinReference = Regex("""(?<![\w.])R\.(string|plurals)\.(\w+)""")
        val xmlReference = Regex("""@(string|plurals)/(\w+)""")
        val required = sortedSetOf<String>()
        sources.files.sortedBy { it.path }.forEach { source ->
            val pattern = if (source.extension == "xml") xmlReference else kotlinReference
            pattern.findAll(source.readText()).forEach { match ->
                required += "${match.groupValues[1]}/${match.groupValues[2]}"
            }
        }
        val builder =
            DocumentBuilderFactory
                .newInstance()
                .apply {
                    setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                }.newDocumentBuilder()
        val catalogs =
            catalogDirectory
                .get()
                .asFile
                .listFiles()
                .orEmpty()
                .filter { it.isDirectory && it.name.startsWith("values") }
                .sortedBy { it.name }
                .mapNotNull { directory ->
                    File(directory, "strings.xml").takeIf(File::isFile)?.let { file ->
                        directory.name to builder.parse(file).documentElement
                    }
                }

        fun entries(root: Element): List<Element> = (0 until root.childNodes.length).mapNotNull { root.childNodes.item(it) as? Element }

        fun key(element: Element) = "${element.tagName}/${element.getAttribute("name")}"
        val base = entries(catalogs.single { it.first == "values" }.second).associateBy(::key)
        require(required.all(base::containsKey)) {
            "Android references missing shared strings: ${required.filterNot(base::containsKey).joinToString()}"
        }
        val output = outputDirectory.get().asFile
        output.deleteRecursively()
        val transformer = TransformerFactory.newInstance().newTransformer()

        fun escapeAndroidText(node: Node) {
            if (node.nodeType == Node.TEXT_NODE || node.nodeType == Node.CDATA_SECTION_NODE) {
                // Android resources drop bare quotes; the shared catalogs store plain ' and " for Compose.
                node.nodeValue = node.nodeValue.replace("'", "\\u0027").replace("\"", "\\u0022")
            }
            for (index in 0 until node.childNodes.length) {
                escapeAndroidText(node.childNodes.item(index))
            }
        }
        catalogs.forEach { (qualifier, root) ->
            val document = builder.newDocument()
            val resources = document.importNode(root, false)
            document.appendChild(resources)
            entries(root).filter { key(it) in required }.forEach {
                val entry = document.importNode(it, true)
                escapeAndroidText(entry)
                resources.appendChild(entry)
            }
            val destination = File(output, "$qualifier/strings.xml")
            destination.parentFile.mkdirs()
            transformer.transform(DOMSource(document), StreamResult(destination))
        }
        logger.lifecycle("Generated Android catalog: ${required.size} keys in ${catalogs.size} resource directories")
    }
}

abstract class VerifyComposeResourcesTask : DefaultTask() {
    @get:InputDirectory
    abstract val apkDirectory: DirectoryProperty

    @get:Input
    abstract val resourcePath: Property<String>

    @TaskAction
    fun verify() {
        val apks =
            apkDirectory
                .get()
                .asFile
                .listFiles { file -> file.extension == "apk" }
                .orEmpty()
        require(apks.isNotEmpty()) { "No APKs found" }
        apks.forEach { file ->
            ZipFile(file).use { apk ->
                require(apk.getEntry(resourcePath.get()) != null) {
                    "Compose string resources are missing from ${file.name}"
                }
            }
        }
    }
}

// navigation3-ui 1.3.0-alpha04 drops z-indices of settled scenes that AnimatedContent can still build
// transitions for, so NavDisplay's zIndices[key] throws NoSuchElementException. A missing z-index reads as 0.
abstract class NavDisplayZIndexFallback : AsmClassVisitorFactory<InstrumentationParameters.None> {
    override fun createClassVisitor(
        classContext: ClassContext,
        nextClassVisitor: ClassVisitor,
    ): ClassVisitor =
        object : ClassVisitor(Opcodes.ASM9, nextClassVisitor) {
            override fun visitMethod(
                access: Int,
                name: String?,
                descriptor: String?,
                signature: String?,
                exceptions: Array<out String>?,
            ): MethodVisitor =
                object : MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, descriptor, signature, exceptions)) {
                    override fun visitMethodInsn(
                        opcode: Int,
                        owner: String,
                        name: String,
                        descriptor: String,
                        isInterface: Boolean,
                    ) {
                        if (owner == "androidx/collection/MutableObjectFloatMap" && name == "get" &&
                            descriptor == "(Ljava/lang/Object;)F"
                        ) {
                            super.visitInsn(Opcodes.FCONST_0)
                            super.visitMethodInsn(opcode, owner, "getOrDefault", "(Ljava/lang/Object;F)F", isInterface)
                        } else {
                            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface)
                        }
                    }
                }
        }

    override fun isInstrumentable(classData: ClassData): Boolean =
        classData.className.startsWith("androidx.navigation3.ui.NavDisplayKt__NavDisplayKt")
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

val appVersion = providers.gradleProperty("appVersion").get()
val bundledLanguageParser =
    DocumentBuilderFactory
        .newInstance()
        .apply { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        .newDocumentBuilder()
val bundledLanguageTags =
    rootProject
        .file("shared/src/commonMain/composeResources")
        .listFiles()
        .orEmpty()
        .asSequence()
        .filter { it.isDirectory && it.name.startsWith("values-") && it.name != "values-xml" }
        .filter { directory ->
            val catalog = File(directory, "strings.xml").takeIf(File::isFile) ?: return@filter false
            val root = bundledLanguageParser.parse(catalog).documentElement
            root.getElementsByTagName("string").length > 0 || root.getElementsByTagName("plurals").length > 0
        }.map { directory ->
            val qualifier = directory.name.removePrefix("values-")
            val languageTag =
                if (qualifier.startsWith("b+")) {
                    qualifier.removePrefix("b+").replace('+', '-')
                } else {
                    qualifier.replace(Regex("-r(?=[A-Z]{2}(?:$|-))"), "-")
                }
            Locale.forLanguageTag(languageTag).toLanguageTag()
        }.filter { it.isNotBlank() && it != "und" }
        .distinct()
        .sorted()
        .toList()
        .ifEmpty { listOf("en") }

android {
    namespace = "com.metrolist.android"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
    ndkVersion = libs.versions.androidNdk.get()

    bundle {
        language {
            enableSplit = false
        }
    }

    defaultConfig {
        applicationId = "com.auri.music"
        minSdk = 24
        targetSdk = 37
        versionCode = 160
        versionName = appVersion

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true

        buildConfigField("Long", "DISCORD_APP_ID", "1447278780795064401L")
        buildConfigField("Boolean", "UPDATER_ENABLED", "true")
        buildConfigField("String", "BUNDLED_LANGUAGE_TAGS", "\"${bundledLanguageTags.joinToString(",")}\"")
    }

    val keystorePath = System.getenv("KEYSTORE_PATH") ?: ""
    val storePassword = System.getenv("KEYSTORE_PASSWORD") ?: ""
    val keyAliasName = System.getenv("KEY_ALIAS") ?: ""
    val keyPasswordVal = System.getenv("KEY_PASSWORD") ?: ""

    val hasReleaseSigning =
        keystorePath.isNotBlank() &&
            storePassword.isNotBlank() &&
            keyAliasName.isNotBlank() &&
            keyPasswordVal.isNotBlank()

    if (hasReleaseSigning) {
        signingConfigs {
            create("release")
        }
        val releaseConfig = signingConfigs["release"]
        releaseConfig.storeFile = File(keystorePath)
        releaseConfig.storePassword = storePassword
        releaseConfig.keyAlias = keyAliasName
        releaseConfig.keyPassword = keyPasswordVal
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            ndk.debugSymbolLevel = "FULL"
            manifestPlaceholders["appLabel"] = "Auri"
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = if (hasReleaseSigning) signingConfigs["release"] else signingConfigs.getByName("debug")
        }
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".benchmark"
            isDebuggable = false
            isProfileable = true
            matchingFallbacks += "release"
        }
        // IzzyOnDroid ships updates itself and must not carry Sentry or Lyprio credentials.
        create("izzy") {
            initWith(getByName("release"))
            buildConfigField("Boolean", "UPDATER_ENABLED", "false")
            matchingFallbacks += "release"
        }
        debug {
            applicationIdSuffix = ".debug"
            manifestPlaceholders["appLabel"] = "Auri Debug"
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    sourceSets {
        getByName("test").resources.directories +=
            rootProject
                .project(
                    ":shared",
                ).layout.buildDirectory
                .dir("generated/assets/copyAndroidMainComposeResourcesToAndroidAssets")
                .get()
                .asFile.absolutePath
        getByName("benchmark") {
            manifest.srcFile("src/benchmark/AndroidManifest.xml")
        }
    }

    packaging {
        dex.useLegacyPackaging = true
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "META-INF/INDEX.LIST"
            excludes += "META-INF/io.netty.versions.properties"
            excludes += "META-INF/CONTRIBUTORS.md"
            excludes += "META-INF/LICENSE.md"
            excludes += "lib/**"
            excludes += "google/protobuf/*.proto"
        }

        jniLibs {
            useLegacyPackaging = true
            keepDebugSymbols +=
                setOf(
                    "**/libandroidx.graphics.path.so",
                    "**/libdatastore_shared_counter.so",
                )
        }
    }

    lint {
        baseline = file("lint-baseline.xml")
        // Test sources are not shipped; analyzing them doubled lint time in CI.
        ignoreTestSources = true
        // Android lint cannot resolve Compose Multiplatform variants or generated resource accessors from :shared.
        disable += "MissingTranslation"
        disable += "MissingQuantity"
        disable += "PluralsCandidate"
        disable += "UnusedResources"
    }
}

val generateAndroidStrings =
    tasks.register<GenerateAndroidStringsTask>("generateAndroidStrings") {
        catalogDirectory.set(rootProject.layout.projectDirectory.dir("shared/src/commonMain/composeResources"))
        sources.from(
            fileTree("src") {
                include("**/*.kt", "**/*.xml")
                exclude("test/**", "androidTest/**")
            },
        )
        sources.from(
            rootProject.fileTree("shared/src/androidMain") {
                include("**/*.kt", "**/*.xml")
            },
        )
        outputDirectory.set(layout.buildDirectory.dir("generated/androidStrings/res"))
    }

@CacheableTask
abstract class BuildAuriCore : DefaultTask() {
    @get:Internal
    abstract val crateDirectory: DirectoryProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceFiles: ConfigurableFileCollection

    @get:Input
    abstract val ndkVersion: Property<String>

    @get:Input
    abstract val minSdk: Property<Int>

    @get:Input
    abstract val rustVersion: Property<String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @get:LocalState
    abstract val targetDirectory: DirectoryProperty

    @get:Internal
    abstract val sdkDirectory: DirectoryProperty

    @TaskAction
    fun build() {
        val compiler = ProcessBuilder("rustc", "--version").redirectErrorStream(true).start()
        val compilerVersion =
            compiler.inputStream
                .bufferedReader()
                .readText()
                .trim()
        require(compiler.waitFor() == 0 && compilerVersion.startsWith("rustc ${rustVersion.get()} ")) {
            "AURI core requires Rust ${rustVersion.get()}; found $compilerVersion"
        }
        val crate = crateDirectory.get().asFile
        val output = outputDirectory.get().asFile
        val targetDirectory = targetDirectory.get().asFile
        val ndk = File(sdkDirectory.get().asFile, "ndk/${ndkVersion.get()}")
        val bin =
            File(ndk, "toolchains/llvm/prebuilt")
                .listFiles()
                ?.firstOrNull { it.isDirectory }
                ?.resolve("bin")
                ?: error("Android NDK ${ndkVersion.get()} is not installed")
        val windows = System.getProperty("os.name").startsWith("Windows")
        val suffix = if (windows) ".cmd" else ""
        val abis =
            listOf(
                Triple("arm64-v8a", "aarch64-linux-android", "aarch64-linux-android"),
                Triple("armeabi-v7a", "armv7-linux-androideabi", "armv7a-linux-androideabi"),
                Triple("x86", "i686-linux-android", "i686-linux-android"),
                Triple("x86_64", "x86_64-linux-android", "x86_64-linux-android"),
            )
        output.deleteRecursively()
        abis.forEach { (abi, target, clangTarget) ->
            val clang = File(bin, "$clangTarget${minSdk.get()}-clang$suffix")
            require(clang.isFile) { "Missing Android linker: $clang" }
            val environment =
                System.getenv().toMutableMap().apply {
                    put("CARGO_TARGET_DIR", targetDirectory.absolutePath)
                    put("CARGO_TARGET_${target.uppercase().replace('-', '_')}_LINKER", clang.absolutePath)
                    put("CC_${target.replace('-', '_')}", clang.absolutePath)
                    put("AR_${target.replace('-', '_')}", File(bin, if (windows) "llvm-ar.exe" else "llvm-ar").absolutePath)
                }
            val command =
                listOf(
                    "cargo",
                    "build",
                    "--locked",
                    "--release",
                    "--manifest-path",
                    File(crate, "Cargo.toml").absolutePath,
                    "--target",
                    target,
                )
            val process =
                ProcessBuilder(command)
                    .directory(crate)
                    .redirectErrorStream(true)
                    .apply { environment().putAll(environment) }
                    .start()
            val buildOutput = process.inputStream.bufferedReader().readText()
            check(process.waitFor() == 0) { "Failed to build AURI Rust core for $abi:\n$buildOutput" }
            val library = File(targetDirectory, "$target/release/libauri_core.so")
            require(library.isFile) { "Missing AURI Rust core for $abi: $library" }
            library.copyTo(File(output, "$abi/libauri_core.so"), overwrite = true)
        }
    }
}

val buildAuriCore =
    tasks.register<BuildAuriCore>("buildAuriCore") {
        crateDirectory.set(rootProject.layout.projectDirectory.dir("auri-core"))
        sourceFiles.from(
            rootProject.files(
                "auri-core/Cargo.toml",
                "auri-core/Cargo.lock",
                "auri-core/clients.json",
                "auri-core/.cargo/config.toml",
            ),
        )
        sourceFiles.from(rootProject.fileTree("auri-core/src"))
        ndkVersion.set(libs.versions.androidNdk)
        minSdk.set(24)
        rustVersion.set("1.99.1")
        sdkDirectory.set(androidComponents.sdkComponents.sdkDirectory)
        targetDirectory.set(layout.buildDirectory.dir("auri-core-target"))
        outputDirectory.set(layout.buildDirectory.dir("auri-core-jniLibs"))
    }

androidComponents {
    onVariants { variant ->
        variant.sources.jniLibs?.addGeneratedSourceDirectory(buildAuriCore, BuildAuriCore::outputDirectory)
        variant.sources.res?.addGeneratedSourceDirectory(generateAndroidStrings, GenerateAndroidStringsTask::outputDirectory)
        variant.instrumentation.transformClassesWith(NavDisplayZIndexFallback::class.java, InstrumentationScope.ALL) {}
        variant.instrumentation.setAsmFramesComputationMode(FramesComputationMode.COMPUTE_FRAMES_FOR_INSTRUMENTED_METHODS)
    }
}

val composeStringsResource =
    "assets/composeResources/com.metrolist.shared.generated.resources/values/strings.commonMain.cvr"

listOf("debug", "release", "benchmark", "izzy").forEach { variant ->
    val verification =
        tasks.register<VerifyComposeResourcesTask>("verify${variant.replaceFirstChar(Char::uppercaseChar)}ComposeResources") {
            apkDirectory.set(layout.buildDirectory.dir("outputs/apk/$variant"))
            resourcePath.set(composeStringsResource)
        }
    tasks.configureEach {
        if (name == "assemble${variant.replaceFirstChar(Char::uppercaseChar)}") finalizedBy(verification)
    }
}

// BuildType.initWith does not inherit variant-specific dependencies.
configurations["benchmarkImplementation"].extendsFrom(configurations["releaseImplementation"])

configurations
    .matching {
        it.name in setOf("debugRuntimeClasspath", "releaseRuntimeClasspath", "benchmarkRuntimeClasspath", "izzyRuntimeClasspath")
    }.configureEach {
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-reflect")
    }

dependencies {
    implementation(project(":shared"))

    implementation(libs.activity)
    implementation(libs.lifecycle.process)
    implementation(libs.androidx.work.runtime)
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)
    implementation(libs.material3)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.navigation3.runtime)

    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)

    implementation(libs.media3.common)
    implementation(libs.media3.exoplayer)
    implementation(project(":opusDecoder"))
    implementation(libs.media3.inspector)
    implementation(libs.media3.exoplayer.hls)
    implementation(libs.media3.session)
    implementation(libs.media3.datasource)
    implementation(libs.media3.ui)

    implementation(libs.coil)
    implementation(libs.coil.network.okhttp)

    implementation(libs.room.runtime)
    implementation(libs.datastore)

    implementation(libs.materialKolor)
    implementation(libs.shimmer)
    implementation(libs.compose.reorderable)

    implementation(libs.timber)
    implementation(libs.coroutines.guava)
    implementation(libs.kotlinx.datetime)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.cio)
    implementation(libs.ktor.client.websockets)
    implementation(libs.okhttp)
    implementation(libs.splashscreen)

    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.junit4)
    testImplementation(libs.junit4)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.ktor.client.content.negotiation)
    testImplementation(libs.ktor.serialization.json)
    testImplementation(libs.robolectric)
    testImplementation(libs.multiplatform.settings.test)
    testImplementation(libs.kotlinx.coroutines.test)

    coreLibraryDesugaring(libs.desugaring)
}

tasks.matching { it.name.endsWith("UnitTestJavaRes") }.configureEach {
    dependsOn(":shared:copyAndroidMainComposeResourcesToAndroidAssets")
}

val javaToolchainService = extensions.getByType<JavaToolchainService>()

tasks.withType<Test>().configureEach {
    jvmArgs("--enable-native-access=ALL-UNNAMED", "--sun-misc-unsafe-memory-access=allow")
    javaLauncher.set(
        javaToolchainService.launcherFor {
            languageVersion.set(JavaLanguageVersion.of(25))
        },
    )
}
