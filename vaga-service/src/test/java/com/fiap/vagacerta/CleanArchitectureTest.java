package com.fiap.vagacerta;

import com.fiap.vagacerta.domain.PersistencePort;
import com.fiap.vagacerta.infra.config.ServiceComposition;
import com.fiap.vagacerta.infra.persistence.dynamodb.DynamoDbPersistenceAdapter;
import com.fiap.vagacerta.infra.persistence.localstack.LocalStackPersistenceAdapter;
import com.fiap.vagacerta.infra.persistence.mock.MockPersistenceAdapter;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CleanArchitectureTest {

    private static final Pattern FORBIDDEN_ARCHITECTURE_IMPORTS = Pattern.compile(
            "^\\s*import\\s+(?:static\\s+)?(?:com\\.fiap\\.vagacerta\\.infra\\.|io\\.quarkus\\.|io\\.quarkiverse\\.amazonservices\\.|software\\.amazon\\.awssdk\\.|org\\.eclipse\\.microprofile\\.|(?:jakarta|javax)\\.(?:enterprise|inject|ws\\.rs|servlet)\\.|java\\.net\\.http\\.|okhttp(?:\\.|$)|org\\.apache\\.http\\.)",
            Pattern.MULTILINE);

    @Test
    void domainAndApplicationMustNotImportInfrastructureFrameworksAwsOrHttp() throws IOException {
        List<String> violations = new ArrayList<>();
        for (String packageName : List.of("domain", "application")) {
            Path sources = findArchitectureSources(packageName);
            try (Stream<Path> files = Files.walk(sources)) {
                files.filter(path -> path.toString().endsWith(".java"))
                        .forEach(path -> collectForbiddenImports(path, violations));
            }
        }
        assertTrue(violations.isEmpty(),
                "Domain/application sources import forbidden packages: " + violations);
    }

    @Test
    void domainMustNotContainAdapters() throws IOException {
        Path domain = findArchitectureSources("domain");
        List<String> adapterFiles = new ArrayList<>();
        try (Stream<Path> files = Files.walk(domain)) {
            files.filter(path -> path.toString().endsWith(".java"))
                    .forEach(path -> {
                        if (path.getFileName().toString().toLowerCase().contains("adapter")) {
                            adapterFiles.add(path.toString());
                        }
                    });
        }
        assertTrue(adapterFiles.isEmpty(), "Adapter classes found in domain package: " + adapterFiles);
    }

    @Test
    void compositionRootSelectsPersistenceAdapterByName() {
        ServiceComposition composition = new ServiceComposition();
        assertInstanceOf(MockPersistenceAdapter.class, composition.compose("mock"));
        assertInstanceOf(LocalStackPersistenceAdapter.class, composition.compose("localstack"));
        assertInstanceOf(DynamoDbPersistenceAdapter.class, composition.compose("dynamodb"));
        assertThrows(IllegalArgumentException.class, () -> composition.compose("unknown"));
    }

    @Test
    void persistencePortRemainsInTheDomain() {
        assertTrue(PersistencePort.class.getPackageName().endsWith("domain"));
    }

    @Test
    void baseProfileUsesMockAndDeclaresTableContract() throws IOException {
        Properties base = loadProfileProperties("application.properties");
        assertEquals("mock", base.getProperty("vaga.persistence.adapter"));
        assertEquals("VagaCertaTable", base.getProperty("vaga.persistence.table-name"));
        assertEquals("INFO", base.getProperty("quarkus.log.level"));
    }

    @Test
    void devProfileSelectsLocalstackWithLocalhostEndpoint() throws IOException {
        Properties dev = loadProfileProperties("application-dev.properties");
        assertEquals("localstack", dev.getProperty("vaga.persistence.adapter"));
        assertEquals("http://localhost:4566", dev.getProperty("vaga.persistence.localstack.endpoint"));
        assertEquals("us-east-1", dev.getProperty("quarkus.dynamodb.aws.region"));
    }

    @Test
    void testProfileSelectsMockWithoutAwsEndpointOrRegion() throws IOException {
        Properties test = loadProfileProperties("application-test.properties");
        assertEquals("mock", test.getProperty("vaga.persistence.adapter"));
        assertFalse(test.containsKey("quarkus.dynamodb.aws.region"));
        assertFalse(test.containsKey("vaga.persistence.localstack.endpoint"));
    }

    @Test
    void prodProfileSelectsDynamodbRequiringAwsRegionWithoutLocalEndpoint() throws IOException {
        Properties prod = loadProfileProperties("application-prod.properties");
        assertEquals("dynamodb", prod.getProperty("vaga.persistence.adapter"));
        assertEquals("${AWS_REGION}", prod.getProperty("quarkus.dynamodb.aws.region"));
        assertFalse(prod.containsKey("vaga.persistence.localstack.endpoint"));
    }

    private static Path findArchitectureSources(String packageName) throws IOException {
        Path modulePath = Paths.get("src/main/java/com/fiap/vagacerta", packageName);
        Path rootPath = Paths.get("vaga-service/src/main/java/com/fiap/vagacerta", packageName);
        if (Files.isDirectory(modulePath)) {
            return modulePath;
        }
        if (Files.isDirectory(rootPath)) {
            return rootPath;
        }
        throw new IOException("Architecture sources not found at " + modulePath + " or " + rootPath);
    }

    private static Properties loadProfileProperties(String name) throws IOException {
        Path[] candidates = {
                Paths.get("src/main/resources/" + name),
                Paths.get("vaga-service/src/main/resources/" + name)
        };
        for (Path candidate : candidates) {
            if (Files.isReadable(candidate)) {
                Properties props = new Properties();
                try (InputStream input = Files.newInputStream(candidate)) {
                    props.load(input);
                }
                return props;
            }
        }
        throw new IOException("Profile properties not found: " + name);
    }

    private static void collectForbiddenImports(Path file, List<String> violations) {
        String content;
        try {
            content = Files.readString(file);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read architecture source " + file, exception);
        }
        Matcher matcher = FORBIDDEN_ARCHITECTURE_IMPORTS.matcher(content);
        while (matcher.find()) {
            violations.add(file + " -> " + matcher.group().trim());
        }
    }
}
