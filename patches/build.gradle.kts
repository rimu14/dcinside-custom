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
    // Morphe Patcher and SMALI are supplied by the `software.morphe.patches` plugin
    // as patcher-provided dependencies (see `morphe-patcher` / `smali` in libs.versions.toml).

    // Android API stubs defined here.
    compileOnly(project(":patches:stub"))
}
