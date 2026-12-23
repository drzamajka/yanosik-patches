group = "app.polishapps"

patches {
    about {
        name = "Yanosik Patches"
        description = "Independent patches for Yanosik, including the Android Auto cluster map"
        source = "https://github.com/drzamajka/yanosik-patches"
        author = "drzamajka and Morphed PL contributors"
        contact = "na"
        website = "https://github.com/drzamajka/yanosik-patches"
        license = "GPLv3"
    }
}

// Keep the published bundle and the generated catalog in sync.
kotlin.sourceSets.named("main") {
    kotlin.exclude(
        "**/BypassAndroidAutoCertificateChecksPatch.kt",
        "**/UnlockProPatch.kt",
    )
}

// Gson is only used by the catalog generator.
val patchListGeneratorClasspath = configurations.create("patchListGeneratorClasspath")
dependencies {
    compileOnly(libs.gson)
    patchListGeneratorClasspath(libs.gson)
}

tasks.register<JavaExec>("generatePatchesList") {
    description = "Generate the Yanosik patch catalog from the built bundle"
    dependsOn("build")

    classpath = sourceSets["main"].runtimeClasspath + patchListGeneratorClasspath
    mainClass.set("util.PatchListGeneratorKt")
}
