package org.egov.filestore.config;

import java.util.Arrays;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

@Configuration
public class CustomCorsConfig {

    @Bean
    public CorsFilter corsFilter() {

//        System.out.println("✅ CORS FILTER LOADED");

        CorsConfiguration config = new CorsConfiguration();
        config.setAllowCredentials(true);

        // ✅ EXACT ORIGINS ONLY (Spring Boot 2.2 limitation)
        config.setAllowedOrigins(Arrays.asList(
                "http://localhost:3000",
                "http://localhost:8080",
                "http://localhost:8083",
                "https://fsm-frontend-iota.vercel.app",
                "https://fsmapi.kdsgroup.co.in"
        ));

        config.setAllowedMethods(Arrays.asList(
                "GET", "POST", "PUT", "DELETE", "OPTIONS"
        ));

        config.setAllowedHeaders(Arrays.asList("*"));

        config.setExposedHeaders(Arrays.asList(
                "Content-Disposition",
                "Content-Type"
        ));

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);

        return new CorsFilter(source);
    }
}


