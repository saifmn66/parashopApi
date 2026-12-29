
package com.example.customer_service.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${app.security.enabled:true}")
    private boolean securityEnabled;

    // ==========================================
    // KEYCLOAK ROLE CONVERTER
    // ==========================================

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {

            Map<String, Object> realmAccess =
                    jwt.getClaim("realm_access");

            if (realmAccess == null) {
                return List.of();
            }

            Object rolesObject = realmAccess.get("roles");

            if (!(rolesObject instanceof Collection<?> roles)) {
                return List.of();
            }

            return roles.stream()
                    .map(Object::toString)
                    .map(String::toUpperCase)
                    .map(role -> (GrantedAuthority)
                            new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();
        });

        return converter;
    }

    // ==========================================
    // SECURITY FILTER CHAIN
    // ==========================================

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtConverter
    ) throws Exception {

        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())

            .sessionManagement(session ->
                    session.sessionCreationPolicy(
                            SessionCreationPolicy.STATELESS
                    )
            );

        // ==========================================
        // SECURITY DISABLED
        // ==========================================

        if (!securityEnabled) {

            http.authorizeHttpRequests(auth ->
                    auth.anyRequest().permitAll()
            );

            return http.build();
        }

        // ==========================================
        // SECURITY ENABLED
        // ==========================================

        http

            .authorizeHttpRequests(auth -> auth

                // ==================================
                // PUBLIC ROUTES
                // ==================================

                .requestMatchers(
                        "/actuator/health",
                        "/actuator/info",
                        "/error"
                ).permitAll()

                .requestMatchers(
                        HttpMethod.POST,
                        "/api/users",
                        "/api/users/login"
                ).permitAll()

                // ==================================
                // ADMIN ROUTES
                // ==================================

                // Get all users
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/users"
                ).hasRole("ADMIN")

                // Search users by email or username
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/users/email/**",
                        "/api/users/username/**"
                ).hasRole("ADMIN")

                // Activate / deactivate users
                .requestMatchers(
                        HttpMethod.PATCH,
                        "/api/users/*/toggle-active"
                ).hasRole("ADMIN")

                // Delete users
                .requestMatchers(
                        HttpMethod.DELETE,
                        "/api/users/*"
                ).hasRole("ADMIN")

                // ==================================
                // USER AND ADMIN ROUTES
                // ==================================

                // Get user by ID
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/users/*"
                ).hasAnyRole("USER", "ADMIN")

                // Update user
                .requestMatchers(
                        HttpMethod.PUT,
                        "/api/users/*"
                ).hasAnyRole("USER", "ADMIN")

                // ==================================
                // ALL OTHER ROUTES
                // ==================================

                .anyRequest().authenticated()
            )

            // ======================================
            // KEYCLOAK JWT AUTHENTICATION
            // ======================================

            .oauth2ResourceServer(oauth ->
                    oauth.jwt(jwt ->
                            jwt.jwtAuthenticationConverter(jwtConverter)
                    )
            );

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of(
                "http://localhost:*",
                "http://127.0.0.1:*"
        ));
        config.setAllowedMethods(List.of(
                "GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"
        ));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    // ==========================================
    // PASSWORD ENCODER
    // ==========================================

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
