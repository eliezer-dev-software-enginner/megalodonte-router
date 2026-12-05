plugins {
    id("java")
    id("maven-publish")
    //id("jacoco")

    // 🛑 CORREÇÃO: Usando o ID e a versão CORRETOS conforme a documentação oficial.
    id("org.openjfx.javafxplugin") version "0.1.0"
}

val jitpackBuild = System.getenv("JITPACK") == "true"
group = if (jitpackBuild) System.getenv("GROUP") else "megalodonte"
version = if (jitpackBuild) System.getenv("VERSION") else "1.0.0-beta"

repositories {
    mavenCentral()
    mavenLocal()
    if (jitpackBuild) maven { url = uri("https://jitpack.io") }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }

    // gerar javadoc
    withSourcesJar()
    withJavadocJar()
}


// 🛑 2. CONFIGURA O PLUGIN DO JAVAFX
javafx {
    // Define a versão do JavaFX para ser usada em todos os módulos
    version = "25.0.1" // Mantida a versão 17.0.10.

    // Lista os módulos JavaFX que sua biblioteca PRECISA para compilar.
    // O plugin adiciona automaticamente a dependência para a sua plataforma de build.
    modules("javafx.controls","javafx.graphics")
}

dependencies {
    // Dependências de teste (mantidas)
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    // Mockito
    testImplementation("org.mockito:mockito-core:5.10.0")
    testImplementation("org.mockito:mockito-junit-jupiter:5.10.0")

    implementation(if (jitpackBuild) "com.github.eliezer-dev-software-enginner:megalodonte-base:0.0.2"
        else "megalodonte:megalodonte-base-desktop:1.0.0-beta")
   //logs
    implementation("org.slf4j:slf4j-api:2.0.17")
}

tasks.test {
    useJUnitPlatform()
}

//tasks.test {
//    useJUnitPlatform()
//    finalizedBy(tasks.jacocoTestReport)
//}

//tasks.jacocoTestReport {
//    reports {
//        xml.required.set(true)
//        html.required.set(true)
//    }
//}
//
//jacoco {
//    toolVersion = "0.8.8"
//}

tasks.jar {
    archiveBaseName.set("megalodonte-router-desktop")

    manifest {
        attributes(
            "Implementation-Title" to "Megalodonte Router",
            "Implementation-Version" to project.version
        )
    }
}

// Configuração de Publicação (mantida)
publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
            artifactId = "megalodonte-router-desktop"
        }
    }
}
