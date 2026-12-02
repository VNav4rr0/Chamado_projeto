package com.vinijoao.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
public class CorsConfig {

    @Value("${FRONTEND_ORIGINS:http://localhost:8081}")
    private String frontendOrigins;

    @Bean
    public UrlBasedCorsConfigurationSource corsConfigurationSource() {

        List<String> origens = Arrays
                .stream(frontendOrigins.split(","))
                .map(String::trim)
                .filter(origem -> !origem.isEmpty())
                .toList();

        CorsConfiguration cors = new CorsConfiguration();

        // Permite somente as origens configuradas
        cors.setAllowedOrigins(origens);

        // Metodos HTTP permitidos
        cors.setAllowedMethods(List.of(
                "GET",
                "POST",
                "PUT",
                "DELETE",
                "PATCH",
                "OPTIONS",
                "HEAD"
        ));

        // Cabecalhos permitidos
        cors.setAllowedHeaders(List.of("*"));

        // Permite o envio do cookie JWT
        cors.setAllowCredentials(true);

        // Cache da requisicao preflight por uma hora
        cors.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource fonte =
                new UrlBasedCorsConfigurationSource();

        fonte.registerCorsConfiguration("/**", cors);

        return fonte;
    }
}