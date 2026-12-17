package com.fiap.vagacerta.infra.config;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileBootstrapIT {

    private static final Duration STARTUP_TIMEOUT = Duration.ofSeconds(30);

    @Test
    void prodBootstrapShouldFailWithoutAwsRegion() throws Exception {
        Process process = startProdProcess(false);
        String output = readUntilExit(process);

        assertFalse(process.exitValue() == 0, output);
        assertTrue(output.contains("AWS_REGION"), output);
    }

    @Test
    void prodBootstrapShouldStartWithAwsRegionWithoutCredentials() throws Exception {
        Process process = startProdProcess(true);
        OutputCollector output = collectOutput(process);

        try {
            assertTrue(output.started.await(STARTUP_TIMEOUT.toSeconds(), TimeUnit.SECONDS), output.value());
            assertTrue(output.value().contains("started in"), output.value());
        } finally {
            stop(process);
            output.join();
        }
    }

    private static Process startProdProcess(boolean withRegion) throws IOException {
        Path moduleDirectory = Path.of(System.getProperty("user.dir"));
        Path runner = moduleDirectory.resolve("target/quarkus-app/quarkus-run.jar");
        ProcessBuilder builder = new ProcessBuilder(
                javaExecutable(),
                "-Dquarkus.profile=prod",
                "-Dquarkus.http.port=0",
                "-Dquarkus.devservices.enabled=false",
                "-jar",
                runner.toString());

        Map<String, String> environment = builder.environment();
        environment.remove("AWS_ACCESS_KEY_ID");
        environment.remove("AWS_SECRET_ACCESS_KEY");
        environment.remove("AWS_SESSION_TOKEN");
        environment.put("AWS_EC2_METADATA_DISABLED", "true");
        if (withRegion) {
            environment.put("AWS_REGION", "us-east-1");
        } else {
            environment.remove("AWS_REGION");
        }
        builder.redirectErrorStream(true);
        return builder.start();
    }

    private static String javaExecutable() {
        String executable = System.getProperty("os.name").toLowerCase().contains("win") ? "java.exe" : "java";
        return Path.of(System.getProperty("java.home"), "bin", executable).toString();
    }

    private static String readUntilExit(Process process) throws Exception {
        boolean exited = process.waitFor(STARTUP_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        if (!exited) {
            stop(process);
            throw new AssertionError("Prod process did not fail within the timeout: " + readOutput(process));
        }
        return readOutput(process);
    }

    private static String readOutput(Process process) throws IOException {
        return new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    }

    private static OutputCollector collectOutput(Process process) {
        OutputCollector collector = new OutputCollector(process);
        collector.start();
        return collector;
    }

    private static void stop(Process process) throws InterruptedException {
        if (process.isAlive()) {
            process.destroy();
            if (!process.waitFor(5, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                process.waitFor(5, TimeUnit.SECONDS);
            }
        }
    }

    private static final class OutputCollector {
        private final Process process;
        private final StringBuilder output = new StringBuilder();
        private final CountDownLatch started = new CountDownLatch(1);
        private final Thread reader;

        private OutputCollector(Process process) {
            this.process = process;
            this.reader = new Thread(this::read, "prod-bootstrap-output");
            this.reader.setDaemon(true);
        }

        private void start() {
            reader.start();
        }

        private void read() {
            try (BufferedReader lines = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = lines.readLine()) != null) {
                    synchronized (output) {
                        output.append(line).append(System.lineSeparator());
                    }
                    if (line.contains("started in")) {
                        started.countDown();
                    }
                }
            } catch (IOException ignored) {
                // The process is terminated by the test after startup is observed.
            }
        }

        private String value() {
            synchronized (output) {
                return output.toString();
            }
        }

        private void join() throws InterruptedException {
            reader.join(5000);
        }
    }
}
