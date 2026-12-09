package com.tuitiondesk.security;

import com.tuitiondesk.config.CorsProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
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
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * HTTP authorization aligned with docs/05-AUTH_RBAC.md.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final String ORG_ADMIN = "ORG_ADMIN";
    private static final String STAFF = "STAFF";
    private static final String[] TENANT_USERS = {ORG_ADMIN, STAFF};

    private final JwtAuthFilter jwtAuthFilter;
    private final CorsProperties corsProperties;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter, CorsProperties corsProperties) {
        this.jwtAuthFilter = jwtAuthFilter;
        this.corsProperties = corsProperties;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/uploads/**").permitAll()

                        .requestMatchers("/api/tenants/**").hasRole("PLATFORM_ADMIN")
                        .requestMatchers("/api/entitlements/**").hasRole("PLATFORM_ADMIN")

                        .requestMatchers("/api/users/**").hasRole(ORG_ADMIN)
                        .requestMatchers("/api/designations/**").hasRole(ORG_ADMIN)

                        .requestMatchers(HttpMethod.GET, "/api/org/logo")
                            .hasAnyRole(TENANT_USERS)
                        .requestMatchers("/api/org/**").hasRole(ORG_ADMIN)

                        .requestMatchers("/api/subjects/**", "/api/courses/**", "/api/batches/**")
                            .hasAnyRole(TENANT_USERS)
                        .requestMatchers("/api/students/**").hasAnyRole(TENANT_USERS)
                        .requestMatchers("/api/enrollments/**").hasAnyRole(TENANT_USERS)
                        .requestMatchers("/api/fees/**").hasAnyRole(TENANT_USERS)
                        .requestMatchers("/api/salaries/**").hasAnyRole(TENANT_USERS)
                        .requestMatchers(HttpMethod.GET, "/api/reports/**").hasAnyRole(TENANT_USERS)
                        .requestMatchers("/api/activity-logs/**").hasAnyRole(TENANT_USERS)

                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll()
                )
                .headers(headers -> headers.frameOptions(frame -> frame.deny()))
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(corsProperties.getAllowedOrigins());
        config.setAllowedMethods(corsProperties.getAllowedMethods());
        config.setAllowedHeaders(corsProperties.getAllowedHeaders());
        config.setAllowCredentials(corsProperties.isAllowCredentials());
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
