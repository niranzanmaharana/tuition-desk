package com.tuitiondesk.security;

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

import java.util.List;

/**
 * HTTP authorization aligned with docs/05-AUTH_RBAC.md.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final String ORG_ADMIN = "ORG_ADMIN";
    private static final String MANAGER = "MANAGER";
    private static final String REGISTRAR = "REGISTRAR";
    private static final String[] TENANT_STAFF = {ORG_ADMIN, MANAGER, REGISTRAR};
    private static final String[] OPS_WRITE = {ORG_ADMIN, MANAGER};

    private final JwtAuthFilter jwtAuthFilter;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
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

                        .requestMatchers("/api/users/**").hasRole(ORG_ADMIN)

                        .requestMatchers(HttpMethod.GET, "/api/org/logo")
                            .hasAnyRole(TENANT_STAFF)
                        .requestMatchers("/api/org/**").hasRole(ORG_ADMIN)

                        // Academics: registrar read-only
                        .requestMatchers(HttpMethod.GET, "/api/subjects/**", "/api/courses/**", "/api/batches/**")
                            .hasAnyRole(TENANT_STAFF)
                        .requestMatchers("/api/subjects/**", "/api/courses/**", "/api/batches/**")
                            .hasAnyRole(OPS_WRITE)

                        // Students: registrar may register + read; edits/bulk are ops
                        .requestMatchers("/api/students/bulk/**").hasAnyRole(OPS_WRITE)
                        .requestMatchers(HttpMethod.POST, "/api/students").hasAnyRole(TENANT_STAFF)
                        .requestMatchers(HttpMethod.POST, "/api/students/*/photo").hasAnyRole(TENANT_STAFF)
                        .requestMatchers(HttpMethod.DELETE, "/api/students/*/photo").hasAnyRole(OPS_WRITE)
                        .requestMatchers(HttpMethod.GET, "/api/students", "/api/students/**")
                            .hasAnyRole(TENANT_STAFF)
                        .requestMatchers(HttpMethod.PUT, "/api/students/**").hasAnyRole(OPS_WRITE)
                        .requestMatchers(HttpMethod.DELETE, "/api/students/**").hasAnyRole(OPS_WRITE)
                        .requestMatchers("/api/students/**").hasAnyRole(OPS_WRITE)

                        // Enrollments: ops only
                        .requestMatchers("/api/enrollments/**").hasAnyRole(OPS_WRITE)

                        // Fees: all staff may record/view
                        .requestMatchers("/api/fees/**").hasAnyRole(TENANT_STAFF)

                        // Reports + activity logs (ORG scope gated in service)
                        .requestMatchers(HttpMethod.GET, "/api/reports/**").hasAnyRole(TENANT_STAFF)
                        .requestMatchers("/api/activity-logs/**").hasAnyRole(TENANT_STAFF)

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
        config.setAllowedOrigins(List.of("http://localhost:4200"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
