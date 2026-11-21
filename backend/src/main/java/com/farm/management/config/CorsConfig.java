package com.farm.management.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
@RequiredArgsConstructor
public class CorsConfig implements WebMvcConfigurer {

    private final CorsProperties corsProperties;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        List<String> allowedOrigins = corsProperties.getAllowedOrigins();
        List<String> allowedMethods = corsProperties.getAllowedMethods();
        List<String> allowedHeaders = corsProperties.getAllowedHeaders();
        List<String> exposedHeaders = corsProperties.getExposedHeaders();

        var registration = registry.addMapping("/**");
        if (allowedOrigins != null && !allowedOrigins.isEmpty()) {
            registration.allowedOrigins(allowedOrigins.toArray(new String[0]));
        }
        if (allowedMethods != null && !allowedMethods.isEmpty()) {
            registration.allowedMethods(allowedMethods.toArray(new String[0]));
        }
        if (allowedHeaders != null && !allowedHeaders.isEmpty()) {
            registration.allowedHeaders(allowedHeaders.toArray(new String[0]));
        }
        if (exposedHeaders != null && !exposedHeaders.isEmpty()) {
            registration.exposedHeaders(exposedHeaders.toArray(new String[0]));
        }
        registration.allowCredentials(corsProperties.isAllowCredentials())
                .maxAge(corsProperties.getMaxAge());
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        List<String> allowedOrigins = corsProperties.getAllowedOrigins();
        List<String> allowedMethods = corsProperties.getAllowedMethods();
        List<String> allowedHeaders = corsProperties.getAllowedHeaders();
        List<String> exposedHeaders = corsProperties.getExposedHeaders();

        if (allowedOrigins != null) {
            configuration.setAllowedOrigins(allowedOrigins);
        }
        if (allowedMethods != null) {
            configuration.setAllowedMethods(allowedMethods);
        }
        if (allowedHeaders != null) {
            configuration.setAllowedHeaders(allowedHeaders);
        }
        if (exposedHeaders != null) {
            configuration.setExposedHeaders(exposedHeaders);
        }
        configuration.setAllowCredentials(corsProperties.isAllowCredentials());
        configuration.setMaxAge(corsProperties.getMaxAge());

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
