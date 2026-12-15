package com.pigit.support;

import org.testcontainers.DockerClientFactory;

/**
 * JUnit {@code @EnabledIf} helper — skips Testcontainers suites when Docker is unavailable.
 */
public final class DockerConditions {

    private DockerConditions() {
    }

    public static boolean dockerAvailable() {
        try {
            return DockerClientFactory.instance().isDockerAvailable();
        } catch (Throwable ignored) {
            return false;
        }
    }
}