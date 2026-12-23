// The extension is pure Java. AGP 9's built-in Kotlin support adds kotlin-stdlib
// automatically, which bloats the .mpe and duplicates kotlin/org.jetbrains classes
// from the host APK. Exclude it so only app.morphe.extension.dcinsidecustom.* ships.
configurations.configureEach {
    exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib")
}

android {
    namespace = "app.morphe.extension.dcinsidecustom"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
    }
}
