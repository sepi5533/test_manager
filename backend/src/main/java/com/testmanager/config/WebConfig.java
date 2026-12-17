package com.testmanager.config;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS for /api/** so the HTML5 frontend can also be served from a separate
 * dev server (e.g. Live Server on :5500). Entries are origin patterns.
 * <p>
 * Local and proxy origins are always allowed on top of the configured list (which an environment variable may
 * replace): the GitHub Codespaces port proxy rewrites the browser's Origin to https://localhost:{port} while the
 * server itself runs on http, so even a same-page write is judged cross-origin and rejected otherwise.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    static final List<String> ALWAYS_ALLOWED = List.of(
            "http://localhost:[*]", "https://localhost:[*]", "http://127.0.0.1:[*]", "https://127.0.0.1:[*]",
            "https://*.app.github.dev");

    private final List<String> allowedOrigins;

    public WebConfig(@Value("${app.cors.allowed-origins:}") List<String> allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        Set<String> origins = new LinkedHashSet<>(ALWAYS_ALLOWED);
        allowedOrigins.stream().map(String::strip).filter(s -> !s.isEmpty()).forEach(origins::add);
        registry.addMapping("/api/**")
                .allowedOriginPatterns(origins.toArray(String[]::new))
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
