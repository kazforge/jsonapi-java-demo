pluginManagement {
    repositories {
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
        exclusiveContent {
            forRepository {
                maven("https://central.sonatype.com/repository/maven-snapshots/") {
                    mavenContent { snapshotsOnly() }
                }
            }
            filter {
                val core = "1.2.0-998ea615f20c92ced74f8d36dce20fbb0a4683de-SNAPSHOT"
                val spring = "1.2.0-2939edf5041d37fb752c32d89f1792bc63570b3b-SNAPSHOT"
                for (module in listOf("annotations", "api", "core", "jackson3", "query")) {
                    includeVersion("com.kazforge", "jsonapi-java-$module", core)
                }
                for (module in listOf("spring-webmvc", "spring-boot-starter", "springdoc")) {
                    includeVersion("com.kazforge", "jsonapi-java-$module", spring)
                }
            }
        }
    }
}

rootProject.name = "jsonapi-java-demo"
include(":examples:jackson3-basic")
include(":examples:spring-boot")
include(":examples:spring-webmvc")
