package com.vinijoao.gateway.config;

import com.vinijoao.gateway.security.CookieBearerTokenConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Flux;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private static final String ADMIN = "ROLE_ADMIN";

    @Value("${FRONTEND_ORIGINS:http://localhost:8081}")
    private String frontendOrigins;

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http,
            CookieBearerTokenConverter tokenConverter,
            ReactiveJwtAuthenticationConverter jwtAuthenticationConverter) {

        Set<String> origensPermitidas = Arrays
                .stream(frontendOrigins.split(","))
                .map(String::trim)
                .filter(origem -> !origem.isEmpty())
                .collect(Collectors.toSet());

        return http

                // Protecao CSRF por validacao explicita da origem.
                .csrf(ServerHttpSecurity.CsrfSpec::disable)

                .cors(Customizer.withDefaults())

                .addFilterAt((exchange, chain) -> {

                    HttpMethod metodo =
                            exchange.getRequest().getMethod();

                    boolean metodoSeguro =
                            HttpMethod.GET.equals(metodo)
                            || HttpMethod.HEAD.equals(metodo)
                            || HttpMethod.OPTIONS.equals(metodo);

                    if (!metodoSeguro) {

                        String origem = exchange.getRequest()
                                .getHeaders()
                                .getOrigin();

                        if (origem == null
                                || !origensPermitidas.contains(origem)) {

                            exchange.getResponse()
                                    .setStatusCode(HttpStatus.FORBIDDEN);

                            return exchange.getResponse().setComplete();
                        }
                    }

                    return chain.filter(exchange);

                }, SecurityWebFiltersOrder.CSRF)

                .authorizeExchange(auth -> auth

                        .pathMatchers(
                                HttpMethod.OPTIONS, "/**"
                        ).permitAll()

                        .pathMatchers(
                                HttpMethod.POST,
                                "/api/auth/register",
                                "/api/auth/login",
                                "/api/auth/logout"
                        ).permitAll()

                        .pathMatchers(
                                "/api/relatorio/**"
                        ).hasAuthority(ADMIN)

                        .pathMatchers(
                                HttpMethod.GET,
                                "/api/atendimento/categorias"
                        ).authenticated()

                        .pathMatchers(
                                "/api/atendimento/**"
                        ).hasAuthority(ADMIN)

                        .pathMatchers(
                                "/api/chamados/**"
                        ).authenticated()

                        .pathMatchers(
                                "/api/auth/me",
                                "/api/usuarios/**"
                        ).authenticated()

                        .anyExchange().authenticated()
                )

                .oauth2ResourceServer(oauth -> oauth
                        .bearerTokenConverter(tokenConverter)
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(
                                jwtAuthenticationConverter
                        ))
                )

                .build();
    }

    @Bean
    public ReactiveJwtAuthenticationConverter
            jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter conversor =
                new JwtGrantedAuthoritiesConverter();

        conversor.setAuthoritiesClaimName("roles");
        conversor.setAuthorityPrefix("");

        ReactiveJwtAuthenticationConverter reativo =
                new ReactiveJwtAuthenticationConverter();

        reativo.setJwtGrantedAuthoritiesConverter(
                jwt -> Flux.fromIterable(conversor.convert(jwt))
        );

        return reativo;
    }
}