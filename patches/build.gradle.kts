group = "app.polishapps"

val clusterOnly = providers.gradleProperty("clusterOnly").orNull == "true"

patches {
    about {
        name = if (clusterOnly) "Yanosik Cluster Map" else "Yanosik Patches"
        description = if (clusterOnly) {
            "Yanosik map on the Android Auto instrument cluster"
        } else {
            "Independent patches for Yanosik, including the Android Auto cluster map"
        }
        source = "https://github.com/drzamajka/yanosik-patches"
        author = "drzamajka and Morphed PL contributors"
        contact = "na"
        website = "https://github.com/drzamajka/yanosik-patches"
        license = "GPLv3"
    }
}

if (clusterOnly) {
    // Keep the standalone bundle separate from the full catalog, including its DEX inputs.
    layout.buildDirectory.set(layout.projectDirectory.dir("build/cluster"))
    kotlin.sourceSets.named("main") {
        kotlin.include(
            "app/polishapps/patches/shared/Constants.kt",
            "app/polishapps/patches/shared/Utils.kt",
            "app/polishapps/patches/yanosik/androidauto/EnableClusterMapPatch.kt",
        )
    }
    sourceSets.named("main") {
        resources.setSrcDirs(emptyList<String>())
    }
    tasks.jar {
        archiveBaseName.set("yanosik-cluster")
    }
} else {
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
}
