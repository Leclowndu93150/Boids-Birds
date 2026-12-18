plugins {
    id("dev.prism")
}

fun Project.forceDependency(notation: String) {
    configurations.configureEach { resolutionStrategy.force(notation) }
}

group = "com.leclowndu93150"
version = "1.0.0"

prism {
    curseMaven()
    maven("Leclowndu93150", "https://maven.leclowndu93150.dev/releases")
    maven("isXander", "https://maven.isxander.dev/releases")

    mod("boids") {
        metadata {
            modId = "boids"
            name = "Boids"
            description = "Replaces the schooling AI of fish and other mobs with a realistic boids flocking simulation. Configurable separation, alignment, and cohesion behaviors."
            license = "MIT"
            author("Leclowndu93150")
            credit("Tomate0613")
        }

        version = "2.0.1"

        publishing {
            changelog = """
        Fixes:
        - Fish no longer swim in circles in small or shallow water, like TerraFirmaCraft rivers and lakes
        - TerraFirmaCraft crayfish and jellyfish are no longer simulated as schooling fish
            """.trimIndent()
            type = STABLE

            publishCommonJar = true

            curseforge {
                accessToken = providers.environmentVariable("CURSEFORGE_TOKEN")
                projectId = "1515836"
            }

            mavenLocal()

            maven {
                name = "Leclowndu93150"
                url = "https://maven.leclowndu93150.dev/releases"
                credentialsFromEnv("MAVEN_USER", "MAVEN_PASS")
            }

            dependencies {
                requires("yacl")
            }
        }

        version("1.20.1") {
            common {
                modImplementation("dev.isxander:yet-another-config-lib:3.6.6+1.20.1-forge")
            }
            fabric {
                rawProject { forceDependency("dev.isxander:yet-another-config-lib:3.6.6+1.20.1-fabric") }
                loaderVersion = "0.19.2"
                fabricApi("0.92.8+1.20.1")
                dependencies {
                    modImplementation("dev.isxander:yet-another-config-lib:3.6.6+1.20.1-fabric")
                    modCompileOnly("curse.maven:modmenu-308702:5162837")
                }
                publishingDependencies {
                    requires("fabric-api")
                    optional("modmenu")
                }
            }
            forge {
                loaderVersion = "47.4.18"
                loaderVersionRange = "[47,)"
                dependencies {
                    modImplementation("dev.isxander:yet-another-config-lib:3.6.6+1.20.1-forge")
                    modRuntimeOnly("curse.maven:aquaculture-60028:7331172")
                    modRuntimeOnly("curse.maven:dragns-livestock-overhaul-1131669:7578482")
                    modRuntimeOnly("curse.maven:geckolib-388172:7553267")
                    modRuntimeOnly("curse.maven:patchouli-306770:7731017")
                }
            }
        }

        version("1.21.1") {
            common {
                implementation("dev.isxander:yet-another-config-lib:3.8.1+1.21.1-neoforge")
            }
            fabric {
                loaderVersion = "0.19.2"
                fabricApi("0.116.11+1.21.1")
                dependencies {
                    modImplementation("dev.isxander:yet-another-config-lib:3.8.1+1.21.1-fabric")
                    modCompileOnly("curse.maven:modmenu-308702:7808443")
                }
                publishingDependencies {
                    requires("fabric-api")
                    optional("modmenu")
                }
            }
            neoforge {
                loaderVersion = "21.1.226"
                loaderVersionRange = "[4,)"
                dependencies {
                    implementation("dev.isxander:yet-another-config-lib:3.8.1+1.21.1-neoforge")
                    runtimeOnly("curse.maven:aquaculture-60028:7901588")
                }
            }
        }

        version("26.1.2") {
            common {
                implementation("curse.maven:yacl-667299:7904437")
            }
            fabric {
                rawProject { forceDependency("curse.maven:yacl-667299:7904436") }
                loaderVersion = "0.19.2"
                fabricApi("0.146.0+26.1.2")
                dependencies {
                    modImplementation("curse.maven:yacl-667299:7904436")
                    modCompileOnly("curse.maven:modmenu-308702:7813924")
                }
                runs {
                    server("pilot") {
                        systemProperty("boids.pilot", "true")
                        runDir = "runs/pilot"
                    }
                    server("watch") {
                        systemProperty("boids.pilot", "true")
                        systemProperty("boids.pilot.watch", "true")
                        runDir = "runs/watch"
                    }
                    run("traceClient") {
                        client()
                        systemProperty("pilot.client", "true")
                        programArg("--quickPlayMultiplayer")
                        programArg("localhost:25565")
                        programArg("--width")
                        programArg("640")
                        programArg("--height")
                        programArg("360")
                        runDir = "runs/traceClient"
                    }
                }
                publishingDependencies {
                    requires("fabric-api")
                    optional("modmenu")
                }
            }
            neoforge {
                loaderVersion = "26.1.2.12-beta"
                loaderVersionRange = "[4,)"
                dependencies {
                    implementation("curse.maven:yacl-667299:7904437")
                }
            }
        }

        version("26.2") {
            common {
                implementation("curse.maven:yacl-667299:8935499")
            }
            fabric {
                rawProject { forceDependency("curse.maven:yacl-667299:8935502") }
                loaderVersion = "0.19.2"
                fabricApi("0.161.0+26.2")
                dependencies {
                    modImplementation("curse.maven:yacl-667299:8935502")
                    modCompileOnly("curse.maven:modmenu-308702:9927914")
                }
                publishingDependencies {
                    requires("fabric-api")
                    optional("modmenu")
                }
            }
            neoforge {
                loaderVersion = "26.2.0.95"
                loaderVersionRange = "[4,)"
                dependencies {
                    implementation("curse.maven:yacl-667299:8935499")
                }
            }
        }

        version("26.3") {
            common {
                implementation("curse.maven:yacl-667299:8935497")
            }
            fabric {
                rawProject { forceDependency("curse.maven:yacl-667299:8935498") }
                loaderVersion = "0.20.1"
                fabricApi("0.167.0+26.3")
                dependencies {
                    modImplementation("curse.maven:yacl-667299:8935498")
                    modCompileOnly("curse.maven:modmenu-308702:9927056")
                }
                publishingDependencies {
                    requires("fabric-api")
                    optional("modmenu")
                }
            }
            neoforge {
                loaderVersion = "26.3.0.118"
                loaderVersionRange = "[4,)"
                dependencies {
                    implementation("curse.maven:yacl-667299:8935497")
                }
            }
        }

        version("26.4") {
            minecraftVersions("26.4", "26.4.1")
            changelog = """
        Additions:
        - Added Minecraft 26.4 and 26.4.1

        Fixes:
        - Fish no longer swim in circles in small or shallow water, like TerraFirmaCraft rivers and lakes
        - TerraFirmaCraft crayfish and jellyfish are no longer simulated as schooling fish
            """.trimIndent()
            common {
                implementation("curse.maven:yacl-667299:10154157")
            }
            fabric {
                rawProject { forceDependency("curse.maven:yacl-667299:10154149") }
                loaderVersion = "0.20.1"
                fabricApi("0.169.4+26.4")
                dependencies {
                    modImplementation("curse.maven:yacl-667299:10154149")
                    modCompileOnly("curse.maven:modmenu-308702:10155875")
                }
                publishingDependencies {
                    requires("fabric-api")
                    optional("modmenu")
                }
            }
            neoforge {
                loaderVersion = "26.4.0.31-beta"
                loaderVersionRange = "[4,)"
                dependencies {
                    implementation("curse.maven:yacl-667299:10154157")
                }
            }
        }
    }

    mod("birds") {
        dependsOn("boids")
        version = "2.0.1"

        metadata {
            modId = "birds"
            name = "Birds"
            description = "Adds flocking birds to the skies of Minecraft. They spawn over forests, plains and meadows and use boids flocking behavior to fly in realistic groups."
            license = "MIT"
            author("Leclowndu93150")
            credit("Tomate0613")
        }

        publishing {
            changelogFile = "modules/birds/CHANGELOG.md"
            type = STABLE

            curseforge {
                accessToken = providers.environmentVariable("CURSEFORGE_TOKEN")
                projectId = "1515841"
            }

            maven {
                name = "Leclowndu93150"
                url = "https://maven.leclowndu93150.dev/releases"
                credentialsFromEnv("MAVEN_USER", "MAVEN_PASS")
            }

            dependencies {
                requires("boids-reforged")
                requires("yacl")
            }
        }

        version("1.20.1") {
            common {
                modCompileOnly("dev.isxander:yet-another-config-lib:3.6.6+1.20.1-forge")
            }
            fabric {
                rawProject { forceDependency("dev.isxander:yet-another-config-lib:3.6.6+1.20.1-fabric") }
                loaderVersion = "0.19.2"
                fabricApi("0.92.8+1.20.1")
                dependencies {
                    modImplementation("dev.isxander:yet-another-config-lib:3.6.6+1.20.1-fabric")
                    modCompileOnly("curse.maven:modmenu-308702:5162837")
                }
                publishingDependencies {
                    requires("fabric-api")
                    requires("yacl")
                    optional("modmenu")
                }
            }
            forge {
                loaderVersion = "47.4.18"
                loaderVersionRange = "[47,)"
                dependencies {
                    modImplementation("dev.isxander:yet-another-config-lib:3.6.6+1.20.1-forge")
                }
            }
        }

        version("1.21.1") {
            common {
                implementation("dev.isxander:yet-another-config-lib:3.8.1+1.21.1-neoforge")
            }
            fabric {
                loaderVersion = "0.19.2"
                fabricApi("0.116.11+1.21.1")
                dependencies {
                    modImplementation("dev.isxander:yet-another-config-lib:3.8.1+1.21.1-fabric")
                    modCompileOnly("curse.maven:modmenu-308702:7808443")
                }
                publishingDependencies {
                    requires("fabric-api")
                    requires("yacl")
                    optional("modmenu")
                }
            }
            neoforge {
                loaderVersion = "21.1.226"
                loaderVersionRange = "[4,)"
                dependencies {
                    implementation("dev.isxander:yet-another-config-lib:3.8.1+1.21.1-neoforge")
                }
            }
        }

        version("26.1.2") {
            common {
                implementation("curse.maven:yacl-667299:7904437")
            }
            fabric {
                rawProject { forceDependency("curse.maven:yacl-667299:7904436") }
                runs {
                    server("pilot") {
                        systemProperty("birds.pilot", "true")
                        runDir = "runs/pilot"
                    }
                    server("watch") {
                        systemProperty("birds.pilot", "true")
                        systemProperty("birds.pilot.watch", "true")
                        runDir = "runs/watch"
                    }
                    run("traceClient") {
                        client()
                        systemProperty("pilot.client", "true")
                        programArg("--quickPlayMultiplayer")
                        programArg("localhost:25565")
                        programArg("--width")
                        programArg("640")
                        programArg("--height")
                        programArg("360")
                        runDir = "runs/traceClient"
                    }
                }
                loaderVersion = "0.19.2"
                fabricApi("0.146.0+26.1.2")
                dependencies {
                    modImplementation("curse.maven:yacl-667299:7904436")
                    modCompileOnly("curse.maven:modmenu-308702:7813924")
                }
                publishingDependencies {
                    requires("fabric-api")
                    requires("yacl")
                    optional("modmenu")
                }
            }
            neoforge {
                loaderVersion = "26.1.2.12-beta"
                loaderVersionRange = "[4,)"
                dependencies {
                    implementation("curse.maven:yacl-667299:7904437")
                }
            }
        }

        version("26.2") {
            common {
                implementation("curse.maven:yacl-667299:8935499")
            }
            fabric {
                rawProject { forceDependency("curse.maven:yacl-667299:8935502") }
                loaderVersion = "0.19.2"
                fabricApi("0.161.0+26.2")
                dependencies {
                    modImplementation("curse.maven:yacl-667299:8935502")
                    modCompileOnly("curse.maven:modmenu-308702:9927914")
                }
                publishingDependencies {
                    requires("fabric-api")
                    requires("yacl")
                    optional("modmenu")
                }
            }
            neoforge {
                loaderVersion = "26.2.0.95"
                loaderVersionRange = "[4,)"
                dependencies {
                    implementation("curse.maven:yacl-667299:8935499")
                }
            }
        }

        version("26.3") {
            common {
                implementation("curse.maven:yacl-667299:8935497")
            }
            fabric {
                rawProject { forceDependency("curse.maven:yacl-667299:8935498") }
                loaderVersion = "0.20.1"
                fabricApi("0.167.0+26.3")
                dependencies {
                    modImplementation("curse.maven:yacl-667299:8935498")
                    modCompileOnly("curse.maven:modmenu-308702:9927056")
                }
                publishingDependencies {
                    requires("fabric-api")
                    requires("yacl")
                    optional("modmenu")
                }
            }
            neoforge {
                loaderVersion = "26.3.0.118"
                loaderVersionRange = "[4,)"
                dependencies {
                    implementation("curse.maven:yacl-667299:8935497")
                }
            }
        }

        version("26.4") {
            minecraftVersions("26.4", "26.4.1")
            changelog = """
        Additions:
        - Added Minecraft 26.4 and 26.4.1
            """.trimIndent()
            common {
                implementation("curse.maven:yacl-667299:10154157")
            }
            fabric {
                rawProject { forceDependency("curse.maven:yacl-667299:10154149") }
                loaderVersion = "0.20.1"
                fabricApi("0.169.4+26.4")
                dependencies {
                    modImplementation("curse.maven:yacl-667299:10154149")
                    modCompileOnly("curse.maven:modmenu-308702:10155875")
                }
                publishingDependencies {
                    requires("fabric-api")
                    requires("yacl")
                    optional("modmenu")
                }
            }
            neoforge {
                loaderVersion = "26.4.0.31-beta"
                loaderVersionRange = "[4,)"
                dependencies {
                    implementation("curse.maven:yacl-667299:10154157")
                }
            }
        }
    }
}
