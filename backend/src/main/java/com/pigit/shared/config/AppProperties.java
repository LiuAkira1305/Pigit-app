package com.pigit.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Application-level configuration properties bound to {@code app.*} in application.yml.
 */
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Cors cors = new Cors();

    public Cors getCors() {
        return cors;
    }

    public void setCors(Cors cors) {
        this.cors = cors;
    }

    public static class Cors {
        /**
         * Comma-separated list of allowed CORS origins.
         */
        private String allowedOrigins = "http://localhost:5173,http://127.0.0.1:5173";

        public String getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(String allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }
    }
}
