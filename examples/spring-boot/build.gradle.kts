plugins {
    java
    alias(libs.plugins.spring.boot)
}

dependencies {
    implementation(platform(libs.spring.boot.bom))
    if (providers.gradleProperty("jsonapiPreviewRepository").isPresent) {
        implementation(libs.jsonapi.preview.starter)
        implementation(libs.jsonapi.preview.springdoc)
        runtimeOnly(libs.springdoc.ui)
    } else {
        implementation(libs.jsonapi.spring.boot.starter)
    }
    implementation(libs.spring.boot.data.jpa)
    implementation(libs.spring.boot.liquibase)
    runtimeOnly(libs.postgresql)

    testImplementation(libs.spring.boot.test)
    testImplementation(libs.testcontainers.junit)
    testImplementation(libs.testcontainers.postgresql)
    testRuntimeOnly(libs.junit.platform.launcher)
}
