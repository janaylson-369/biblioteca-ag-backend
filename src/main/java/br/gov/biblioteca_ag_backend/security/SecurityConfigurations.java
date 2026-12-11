package br.gov.biblioteca_ag_backend.security;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfigurations {

    private final SecurityFilter securityFilter;

    public SecurityConfigurations(
            SecurityFilter securityFilter
    ) {
        this.securityFilter = securityFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity httpSecurity,
            CorsConfigurationSource corsConfigurationSource
    ) throws Exception {

        return httpSecurity

                .csrf(csrf -> csrf.disable())

                .cors(cors -> cors.configurationSource(
                        corsConfigurationSource
                ))

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .exceptionHandling(exception -> exception

                        .authenticationEntryPoint(
                                (request, response, erro) ->
                                        responderErro(
                                                response,
                                                HttpServletResponse.SC_UNAUTHORIZED,
                                                "autenticacao",
                                                "Autenticação necessária ou inválida."
                                        )
                        )

                        .accessDeniedHandler(
                                (request, response, erro) ->
                                        responderErro(
                                                response,
                                                HttpServletResponse.SC_FORBIDDEN,
                                                "autorizacao",
                                                "Você não possui permissão para realizar esta operação."
                                        )
                        )
                )

                .authorizeHttpRequests(author -> author

                        .requestMatchers(
                                CorsUtils::isPreFlightRequest
                        ).permitAll()

                        // Autenticação

                        .requestMatchers(
                                HttpMethod.POST,
                                "/auth/login"
                        ).permitAll()

                        // Catálogo público

                        .requestMatchers(
                                HttpMethod.GET,
                                "/livros",
                                "/livros/**",
                                "/autores",
                                "/autores/**",
                                "/categorias",
                                "/categorias/**",
                                "/capas/**"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.HEAD,
                                "/livros",
                                "/livros/**",
                                "/autores",
                                "/autores/**",
                                "/categorias",
                                "/categorias/**",
                                "/capas/**"
                        ).permitAll()

                        // Cadastro administrativo

                        .requestMatchers(
                                HttpMethod.POST,
                                "/usuarios/administrativo"
                        ).hasRole("ADMIN")

                        // Cadastro de leitores

                        .requestMatchers(
                                HttpMethod.POST,
                                "/usuarios"
                        ).hasAnyRole(
                                "ADMIN",
                                "BIBLIOTECARIO"
                        )

                        // Demais endpoints

                        .anyRequest().authenticated()
                )

                .addFilterBefore(
                        securityFilter,
                        UsernamePasswordAuthenticationFilter.class
                )

                .build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(

            @Value("${app.security.cors.allowed-origins:http://localhost:5173,http://localhost:3000}")
            String origensPermitidas

    ) {

        CorsConfiguration configuration =
                new CorsConfiguration();

        configuration.setAllowedOrigins(
                Arrays.stream(origensPermitidas.split(","))
                        .map(String::trim)
                        .filter(origem -> !origem.isBlank())
                        .toList()
        );

        configuration.setAllowedMethods(
                List.of(
                        "GET",
                        "POST",
                        "PUT",
                        "PATCH",
                        "DELETE",
                        "OPTIONS",
                        "HEAD"
                )
        );

        configuration.setAllowedHeaders(
                List.of(
                        "Authorization",
                        "Content-Type",
                        "Accept"
                )
        );

        configuration.setExposedHeaders(List.of("Retry-After"));

        configuration.setAllowCredentials(false);

        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
                "/**",
                configuration
        );

        return source;
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration
    ) throws Exception {

        return configuration.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder();
    }

    @Bean
    public FilterRegistrationBean<SecurityFilter> securityFilterRegistration(
            SecurityFilter filter
    ) {

        FilterRegistrationBean<SecurityFilter> registration =
                new FilterRegistrationBean<>(filter);

        registration.setEnabled(false);

        return registration;
    }

    private void responderErro(
            HttpServletResponse response,
            int status,
            String campo,
            String mensagem
    ) throws IOException {

        response.setStatus(status);

        response.setContentType("application/json");

        response.setCharacterEncoding(
                StandardCharsets.UTF_8.name()
        );

        response.getWriter().write(
                """
                {
                    "errors": {
                        "%s": "%s"
                    }
                }
                """.formatted(campo, mensagem)
        );
    }
}