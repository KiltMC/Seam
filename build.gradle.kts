plugins {
    alias(libs.plugins.kotlin)
}

group = "xyz.bluspring"
version = "1.0.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation(libs.mixin)
    implementation(libs.mixin.extras)
    implementation(libs.slf4j)
    implementation(libs.guava)
    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(21)
}

tasks.test {
    useJUnitPlatform()
}
