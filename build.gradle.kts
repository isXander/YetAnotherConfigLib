import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    id("dev.kikugie.stonecutter")
    id("dev.isxander.modstitch.base")

    kotlin("jvm")

    id("me.modmuss50.mod-publish-plugin")
    `maven-publish`
    signing
    id("dev.isxander.secrets")

    id("org.ajoberstar.grgit")
}

// version stuff
val mcVersion = property("mcVersion")!!.toString()
val mcSemverVersion = stonecutter.current.version
val versionWithoutMC = property("modVersion")!!.toString()

val isAlpha = "alpha" in versionWithoutMC
val isBeta = "beta" in versionWithoutMC

// loader stuff
val isFabric = modstitch.isLoom
val isNeoforge = modstitch.isModDevGradleRegular
val isForge = modstitch.isModDevGradleLegacy
val isForgeLike = modstitch.isModDevGradle
val loader = when {
    isFabric -> "fabric"
    isNeoforge -> "neoforge"
    isForge -> "forge"
    else -> error("Unknown loader")
}

val snapshotVer = "${grgit.branch.current().name.replace('/', '.')}-SNAPSHOT"
if (System.getenv().containsKey("GITHUB_ACTIONS")) {
    version = "$version+$snapshotVer"
}

val testmod by sourceSets.registering {
    compileClasspath += sourceSets.main.get().compileClasspath
    runtimeClasspath += sourceSets.main.get().runtimeClasspath
}

sourceSets.test {
    compileClasspath += sourceSets.main.get().compileClasspath
    runtimeClasspath += sourceSets.main.get().runtimeClasspath
}

modstitch {
    minecraftVersion = mcVersion

    parchment {
        prop("parchment.version") { mappingsVersion = it }
        prop("parchment.minecraft") { minecraftVersion = it }
    }

    metadata {
        fun prop(property: String, block: (String) -> Unit) {
            prop(property, ifNull = {""}) { block(it) }
        }

        prop("modId") { modId = it }
        prop("modName") { modName = it }
        modVersion = if (System.getenv().containsKey("GITHUB_ACTIONS")) {
            "$versionWithoutMC+$snapshotVer"
        } else {
            "$versionWithoutMC+${stonecutter.current.project}"
        }
        modGroup = "dev.isxander"
        prop("modDescription") { modDescription = it }
        modLicense = "LGPL-3.0-or-later"
        modAuthor = "isXander"

        prop("githubProject") { replacementProperties.put("github", it) }
        prop("meta.mcDep") { replacementProperties.put("mc", it) }
        prop("meta.loaderDep") { replacementProperties.put("loaderVersion", it) }
        prop("deps.fabricApi") { replacementProperties.put("fapi", it) }
    }

    loom {
        prop("deps.fabricLoader", required = true) { fabricLoaderVersion = it }

        configureLoom {
            runConfigs.configureEach {
                ideConfigGenerated(false)
            }
            runs {
                register("testmodClient") {
                    client()
                    name = "Testmod Client"
                    source(testmod.name)
                    ideConfigGenerated(true)
                    runDir("../../run")
                }
            }
        }
    }

    moddevgradle {
        prop("deps.neoforge") { neoForgeVersion = it }
        prop("deps.forge") { forgeVersion = it }

        configureNeoForge {
            runs {
                register("testmodClient") {
                    client()
                    sourceSet = testmod
                    gameDirectory = layout.projectDirectory.dir("../../run")
                }
            }

            mods {
                register("testmod") {
                    sourceSet(testmod.get())
                }
                register("main") {
                    sourceSet(sourceSets.main.get())
                }
            }
        }
    }

    mixin {
        addMixinsToModManifest = true

        configs.register("yacl")
        if (isFabric) configs.register("yacl-fabric")
    }

    createProxyConfigurations(testmod.get())
}

stonecutter {
    constants {
        put("fabric", modstitch.isLoom)
        put("neoforge", modstitch.isModDevGradleRegular)
        put("forge", modstitch.isModDevGradleLegacy)
        put("forgelike", modstitch.isModDevGradle)
    }

    dependencies {
        put("fapi", (findProperty("deps.fabricApi")?.toString() ?: "0.0.0"))
    }

    replacements {
        string {
            direction = eval(current.version, ">=1.21.11")
            replace("ResourceLocation", "Identifier")
        }
        string {
            direction = eval(current.version, ">=1.21.11")
            replace("import net.minecraft.Util;", "import net.minecraft.util.Util;")
        }
    }
}

repositories {
    maven("https://prmaven.neoforged.net/NeoForge/pr3198") {
        content {
            includeModule("net.neoforged", "neoforge")
        }
    }
}

// MDG 2.0.137 (via Modstitch 0.8.4) defaults to NFRT 2.0.18, which cannot build 26.3 see [neoforged/NeoForge#3490](https://github.com/neoforged/NeoForge/issues/3490)
// Remove once Modstitch updates to MDG 2.0.138 or later, which defaults to NFRT 2.0.31
configurations.all {
    resolutionStrategy.eachDependency {
        if (requested.group == "net.neoforged" && requested.name == "neoform-runtime") {
            useVersion("2.0.31")
        }
    }
}

dependencies {
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    fun Dependency?.jij() = this?.also(::modstitchJiJ)

    prop("deps.mixinExtras") {
        when {
            isFabric -> modstitchImplementation("io.github.llamalad7:mixinextras-fabric:$it").jij()
            isNeoforge -> implementation("io.github.llamalad7:mixinextras-neoforge:$it").jij()
            isForge -> {
                compileOnly("io.github.llamalad7:mixinextras-common:$it")
                implementation("io.github.llamalad7:mixinextras-forge:$it").jij()
            }
            else -> error("Unknown loader")
        }
    }

    fun modDependency(
        id: String,
        artifactGetter: (String) -> Any,
        requiredByDependants: Boolean = false,
        supportsRuntime: Boolean = true,
        extra: (runtime: Boolean) -> Unit = {}
    ) {
        prop("deps.$id") { modVersion ->
            val noRuntime = prop("deps.$id.noRuntime") { it.toBoolean() } == true
            require(noRuntime || supportsRuntime) { "No runtime is not supported for $id" }

            val configuration = if (requiredByDependants) {
                if (noRuntime) "modstitchModCompileOnlyApi" else "modstitchModApi"
            } else {
                if (noRuntime) "modstitchModCompileOnly" else "modstitchModImplementation"
            }

            configuration(artifactGetter(modVersion))

            extra(!noRuntime)
        }
    }

    if (isFabric) {
        modDependency("fabricApi", { platform("net.fabricmc.fabric-api:fabric-api-bom:$it") }, requiredByDependants = true) { runtime ->
            modstitchModApi("net.fabricmc.fabric-api:fabric-resource-loader-v1")
        }

        modDependency("fabricLangKotlin", { "net.fabricmc:fabric-language-kotlin:${it}" })
    }
    if (isNeoforge) {
        //modstitchModRuntimeOnly("thedarkcolour:kotlinforforge-neoforge:${findProperty("deps.kotlinForForge")}")
    }

    listOf(
        "imageio:imageio-core",
        "imageio:imageio-webp",
        "imageio:imageio-metadata",
        "common:common-lang",
        "common:common-io",
        "common:common-image",
    ).forEach {
        modstitchApi("com.twelvemonkeys.$it:${findProperty("deps.imageio")}")
            .jij()
    }

    listOf(
        "json",
        "gson"
    ).forEach {
        modstitchApi("org.quiltmc.parsers:$it:${findProperty("deps.quiltParsers")}")
            .jij()
    }

    "testmodImplementation"(sourceSets.main.get().output)
}

tasks.test {
    useJUnitPlatform()
    systemProperty("yacl.test.loader", loader)
    workingDir = layout.buildDirectory.get().asFile.also { it.mkdirs() }
}

val releaseModVersion by tasks.registering {
    group = "yacl/versioned"

    dependsOn("publishMods")

    if (!project.publishMods.dryRun.get()) {
        dependsOn("publishModPublicationToXanderReleasesRepository")
    }
}
createActiveTask(releaseModVersion)

val finalJarTasks = listOf(
    modstitch.finalJarTask
)
val buildAndCollect by tasks.registering(Copy::class) {
    group = "yacl/versioned"

    finalJarTasks.forEach { jar ->
        dependsOn(jar)
        from(jar.flatMap { it.archiveFile })
    }

    into(rootProject.layout.buildDirectory.dir("finalJars"))
}
createActiveTask(buildAndCollect)

java {
    withSourcesJar()
    withJavadocJar()
}

tasks.javadoc {
    isFailOnError = false
}

publishMods {
    dryRun.set(false)

    displayName.set("$versionWithoutMC for $loader $mcVersion")

    file = modstitch.finalJarTask.flatMap { it.archiveFile }

    fun versionList(prop: String) = findProperty(prop)?.toString()
        ?.split(',')
        ?.map { it.trim() }
        ?: emptyList()

    // modrinth and curseforge use different formats for snapshots. this can be expressed globally
    val stableMCVersions = versionList("pub.stableMC")

    changelog = rootProject.file("changelog.md").readText()
    type = when {
        isAlpha -> ALPHA
        isBeta -> BETA
        else -> STABLE
    }

    modLoaders.add(loader)

    modrinth {
        projectId = providers.gradleProperty("pub.modrinthId")
        accessToken = secrets.gradleProperty("modrinth.accessToken")

        minecraftVersions.addAll(stableMCVersions)
        minecraftVersions.addAll(versionList("pub.modrinthMC"))

        announcementTitle = "Download $mcVersion for ${loader.replaceFirstChar { it.uppercase() }} from Modrinth"

        if (isFabric) {
            requires { slug.set("fabric-api") }
        }
    }

    curseforge {
        projectId = providers.gradleProperty("pub.curseforgeId")
        projectSlug = providers.gradleProperty("pub.curseforgeSlug")
        accessToken = secrets.gradleProperty("curseforge.accessToken")

        minecraftVersions.addAll(stableMCVersions)
        minecraftVersions.addAll(versionList("pub.curseMC"))

        announcementTitle = "Download $mcVersion for ${loader.replaceFirstChar { it.uppercase() }} from CurseForge"

        clientRequired = true
        serverRequired = false

        if (isFabric) {
            requires { slug.set("fabric-api") }
        }
    }
}
publishing {
    publications {
        register<MavenPublication>("mod") {
            from(components["java"])

            groupId = "dev.isxander"
            artifactId = "yet-another-config-lib"
            version = modstitch.metadata.modVersion.get()

            pom {
                name = modstitch.metadata.modName
                description = modstitch.metadata.modDescription
                url = "https://www.isxander.dev/projects/yet-another-config-lib"
                licenses {
                    license {
                        name = "LGPL-3.0-or-later"
                        url = "https://www.gnu.org/licenses/lgpl-3.0.en.html"
                    }
                }
                developers {
                    developer {
                        id = "isXander"
                        name = "Xander"
                        email = "business@isxander.dev"
                    }
                }
                scm {
                    url = "https://github.com/isXander/YetAnotherConfigLib"
                    connection = "scm:git:git//github.com/isXander/YetAnotherConfigLib.git"
                    developerConnection = "scm:git:ssh://git@github.com/isXander/YetAnotherConfigLib.git"
                }
            }
        }
    }
    repositories {
        mavenLocal()

        maven(url = "https://maven.isxander.dev/releases") {
            name = "Xander"
            credentials {
                username = secrets.gradleProperty("maven.username").orNull
                password = secrets.gradleProperty("maven.password").orNull
            }
        }
    }
}

val signingKeyProvider = secrets.gradleProperty("signing.secretKey")
val signingPasswordProvider = secrets.gradleProperty("signing.password")
signing {
    sign(publishing.publications["mod"])
}
// not configuration cache friendly, but neither is the whole of signing plugin
// this plugin does not support lazy configuration of signing keys
gradle.taskGraph.whenReady {
    val willSign = allTasks.any { it.name.startsWith("sign") }
    if (willSign) {
        signing {
            val signingKey = signingKeyProvider.orNull
            val signingPassword = signingPasswordProvider.orNull

            isRequired = signingKey != null && signingPassword != null
            if (isRequired) {
                useInMemoryPgpKeys(signingKey, signingPassword)
            } else {
                logger.error("Signing keys not found; skipping signing!")
            }
        }
    }
}

tasks {
    withType<KotlinCompile> {
        compilerOptions {
            jvmTarget = modstitch.javaVersion.map { JvmTarget.fromTarget(it.toString()) }
        }

        dependsOn("stonecutterGenerate")
    }
}

tasks.named("generateModMetadata") {
    dependsOn("stonecutterGenerate")
}
modstitch.moddevgradle {
    modstitch.onEnable {
        tasks.named("createMinecraftArtifacts") {
            dependsOn("stonecutterGenerate")
        }
    }
}

fun <T> prop(property: String, required: Boolean = false, ifNull: () -> String? = { null }, block: (String) -> T?): T? {
    return ((System.getenv(property) ?: findProperty(property)?.toString())
        ?.takeUnless { it.isBlank() }
        ?: ifNull())
        .let { if (required && it == null) error("Property $property is required") else it }
        ?.let(block)
}

fun createActiveTask(
    taskProvider: TaskProvider<*>? = null,
    taskName: String? = null,
    internal: Boolean = false
): String {
    val taskExists = taskProvider != null || taskName!! in tasks.names
    val task = taskProvider ?: taskName?.takeIf { taskExists }?.let { tasks.named(it) }
    val taskName = when {
        taskProvider != null -> taskProvider.name
        taskName != null -> taskName
        else -> error("Either taskProvider or taskName must be provided")
    }
    val activeTaskName = "${taskName}Active"

    if (stonecutter.current.isActive) {
        rootProject.tasks.register(activeTaskName) {
            group = "yacl${if (internal) "/versioned" else ""}"

            task?.let { dependsOn(it) }
        }
    }

    return activeTaskName
}
