pluginManagement {
    repositories {
        mavenCentral()
    }
}

val previewRepository = providers.gradleProperty("jsonapiPreviewRepository")

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        previewRepository.orNull?.let { directory ->
            exclusiveContent {
                forRepository { maven { url = uri(directory) } }
                filter { includeVersionByRegex("com[.]kazforge", "jsonapi-java-.*", ".*-SNAPSHOT") }
            }
        }
        mavenCentral()
    }
}

rootProject.name = "jsonapi-java-demo"
include(":examples:jackson3-basic")
include(":examples:spring-boot")
include(":examples:spring-webmvc")
