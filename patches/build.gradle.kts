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

// Separate configuration so gson is available at runtime for the
// generatePatchesList task but never bundled into the APK.
val patchListGeneratorClasspath = configurations.create("patchListGeneratorClasspath")

dependencies {
    compileOnly(libs.gson)
    patchListGeneratorClasspath(libs.gson)
}

tasks {
    register<JavaExec>("generatePatchesList") {
        description = "Generate the Yanosik patch catalog from the built bundle"

        dependsOn(build)

        classpath = sourceSets["main"].runtimeClasspath + patchListGeneratorClasspath
        mainClass.set("util.PatchListGeneratorKt")
    }
}
