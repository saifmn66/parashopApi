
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
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${app.security.enabled:false}")
    private boolean securityEnabled;

    /**
     * Extract Keycloak realm roles from JWT.
     * Lowercase Keycloak roles are converted to uppercase Spring roles.
     *
     * user  -> ROLE_USER
     * admin -> ROLE_ADMIN
     */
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

    /**
     * Configure public and protected endpoints.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtConverter
    ) throws Exception {

        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session ->
                    session.sessionCreationPolicy(
                            SessionCreationPolicy.STATELESS
                    )
            );

        if (!securityEnabled) {

            // Security disabled (development only)
            http.authorizeHttpRequests(auth ->
                    auth.anyRequest().permitAll()
            );

        } else {

            http
                .authorizeHttpRequests(auth -> auth

                    // =====================================
                    // PUBLIC ENDPOINTS
                    // =====================================

                    .requestMatchers(
                            "/actuator/health",
                            "/actuator/info"
                    ).permitAll()

                    .requestMatchers(
                            HttpMethod.POST,
                            "/api/users",
                            "/api/users/login"
                    ).permitAll()

                    // =====================================
                    // ADMIN ENDPOINTS
                    // =====================================

                    // List all users
                    .requestMatchers(
                            HttpMethod.GET,
                            "/api/users"
                    ).hasRole("ADMIN")

                    // Search users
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

                    // =====================================
                    // AUTHENTICATED ENDPOINTS
                    // =====================================

                    // Get user profile
                    .requestMatchers(
                            HttpMethod.GET,
                            "/api/users/*"
                    ).hasAnyRole("USER", "ADMIN")

                    // Update user profile
                    .requestMatchers(
                            HttpMethod.PUT,
                            "/api/users/*"
                    ).hasAnyRole("USER", "ADMIN")

                    // Everything else requires authentication
                    .anyRequest().authenticated()
                )

                // JWT validation using Keycloak
                .oauth2ResourceServer(oauth ->
                    oauth.jwt(jwt ->
                        jwt.jwtAuthenticationConverter(jwtConverter)
                    )
                );
        }

        return http.build();
    }

    /**
     * Password encoder for local application passwords.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
