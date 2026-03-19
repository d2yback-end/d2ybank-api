package com.d2y.bank.security;

import com.d2y.bank.security.filter.JwtAuthenticationFilter;
import com.d2y.bank.security.filter.RateLimitFilter;
import com.d2y.bank.security.handler.CustomAccessDeniedHandler;
import com.d2y.bank.security.handler.CustomAuthenticationEntryPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

/**
 * Master Security Configuration for D2YBank.
 *
 * Three tiers of endpoint security:
 *
 *   /api/v1/pub/**    → Public (no auth required) — login, register, OTP verification
 *   /api/v1/client/** → Client App (ROLE_CUSTOMER required) — nasabah mobile/web
 *   /api/v1/cms/**    → CMS Internal (ROLE_ADMIN or ROLE_OPERATOR required) — internal bank staff
 *
 * JWT filter runs before UsernamePasswordAuthenticationFilter.
 * Rate limit filter runs after JWT filter (needs userId context).
 * Session management is STATELESS (JWT-based, no server-side session).
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final RateLimitFilter rateLimitFilter;
    private final CustomAuthenticationEntryPoint authenticationEntryPoint;
    private final CustomAccessDeniedHandler accessDeniedHandler;
    private final CorsConfigurationSource corsConfigurationSource;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /**
     * Primary security filter chain.
     */
    @Bean
    @Order(1)
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // Disable CSRF — stateless JWT API, no browser cookies
                .csrf(AbstractHttpConfigurer::disable)

                // CORS
                .cors(cors -> cors.configurationSource(corsConfigurationSource))

                // Session: STATELESS — no HttpSession, no JSESSIONID cookie
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // Exception handling with custom JSON responses
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))

                // ── URL-Based Authorization Rules ──────────────────────
                .authorizeHttpRequests(auth -> auth

                        // Public endpoints — NO authentication required
                        .requestMatchers("/api/v1/pub/**").permitAll()

                        // Swagger / OpenAPI — allow access
                        .requestMatchers(
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html"
                        ).permitAll()

                        // Actuator health — allow for load balancer probes
                        .requestMatchers("/actuator/health").permitAll()

                        // CMS endpoints — require ADMIN or OPERATOR role
                        .requestMatchers("/api/v1/cms/**").hasAnyRole("ADMIN", "OPERATOR")

                        // Client App endpoints — require CUSTOMER role
                        .requestMatchers("/api/v1/client/**").hasRole("CUSTOMER")

                        // Preflight OPTIONS — always allow
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // Everything else — must be authenticated
                        .anyRequest().authenticated()
                )

                // ── Filter Chain Order ─────────────────────────────────
                // JWT Auth → Rate Limit → Spring Security filters
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(rateLimitFilter, JwtAuthenticationFilter.class);

        return http.build();
    }
}
