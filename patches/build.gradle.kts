group = "app.morphe"

patches {
    about {
        name = "DCInside Custom Patches"
        description = "Custom wildcard block patches for DCInside."
        // Replace OWNER with your GitHub username/org before publishing.
        source = "https://github.com/rimu14/dcinside-custom"
        author = "dcinside-custom"
        contact = "na"
        website = "na"
        license = "GNU General Public License v3.0"
    }
}

dependencies {
    // Used by JsonGenerator.
    implementation(libs.gson)
    implementation(kotlin("metadata-jvm"))

    // Required due to smali, or build fails. Can be removed once smali is bumped.
    implementation(libs.guava)

    implementation(libs.morphe.patches.library) {
        // The patcher-provided classpath supplies the matching Smali revision.
        exclude(group = "com.github.MorpheApp.smali")
    }

    implementation(libs.apksig)

    // Android API stubs defined here.
    compileOnly(project(":patches:stub"))
}
