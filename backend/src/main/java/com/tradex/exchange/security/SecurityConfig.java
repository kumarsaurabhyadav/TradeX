package com.tradex.exchange.security;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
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

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    private final String[] allowedOrigins;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter,
            @Value("${tradex.cors.allowed-origins:http://localhost:5173}")
            String[] allowedOrigins) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.allowedOrigins = allowedOrigins;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public AuthenticationManager authenticationManager(
            CustomUserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) {

        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);

        return new ProviderManager(provider);
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration =
            new CorsConfiguration();

        configuration.setAllowedOrigins(
            Arrays.asList(allowedOrigins)
        );

        configuration.setAllowedMethods(
            List.of(
                "GET",
                "POST",
                "PUT",
                "PATCH",
                "DELETE",
                "OPTIONS"
            )
        );

        configuration.setAllowedHeaders(
            List.of("*")
        );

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
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            CorsConfigurationSource corsConfigurationSource)
            throws Exception {

        http
                .cors(cors -> cors.configurationSource(
                        corsConfigurationSource))
                .csrf(csrf -> csrf.disable())
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(
                        SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Dedicated admin module

                        .requestMatchers(
                                "/api/v1/admin",
                                "/api/v1/admin/**"
                        )
                        .hasRole("ADMIN")
                        // Public endpoints
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/register",
                                "/api/v1/auth/login")
                        .permitAll()
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/health",
                                "/api/v1/info",
                                "/actuator/health",
                                "/actuator/health/**")
                        .permitAll()
                        // Public stock market data
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/stocks",
                                "/api/v1/stocks/**")
                        .permitAll()
                        // Admin-only stock management
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/stocks/**",
                                "/api/v1/stocks")
                        .hasRole("ADMIN")
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/v1/stocks/**")
                        .hasRole("ADMIN")
                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/v1/stocks/**")
                        .hasRole("ADMIN")
                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/v1/stocks/**")
                        .hasRole("ADMIN")
                        // User profile
                        .requestMatchers(
                                "/api/v1/users/me")
                        .authenticated()
                        // Admin user management
                        .requestMatchers(
                                "/api/v1/users/**")
                        .hasRole("ADMIN")
                        // Trader wallet access
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/wallet")
                        .hasRole("TRADER")
                        // Financial ledger access
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/ledger/**")
                        .hasRole("TRADER")
                        // Trader order management
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/orders",
                                "/api/v1/orders/*/cancel")
                        .hasRole("TRADER")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/orders",
                                "/api/v1/orders/*")
                        .hasRole("TRADER")
                        // Trader portfolio access
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/portfolio",
                                "/api/v1/portfolio/**")
                        .hasRole("TRADER")
                        // Public market depth access
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/orderbook/**")
                        .permitAll()
                        // Public market trade history

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/trades/market/**")
                        .permitAll()
                        // Private trader trade history

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/trades/**")
                        .hasRole("TRADER")
                        // WebSocket handshake
                        .requestMatchers(
                                HttpMethod.GET,
                                "/ws")
                        .permitAll()
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/marketdata/angelone/connect"
                        ).hasRole("ADMIN")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/marketdata/ltp"
                        ).hasAnyRole("ADMIN", "TRADER")
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/marketdata/instruments/refresh"
                        ).hasRole("ADMIN")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/marketdata/instruments",
                                "/api/v1/marketdata/instruments/**",
                                "/api/v1/marketdata/quote/**"
                        ).hasAnyRole("ADMIN", "TRADER")
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/marketdata/stream/ensure/*"
                        ).hasAnyRole("ADMIN", "TRADER")
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/marketdata/stream/**"
                        ).hasRole("ADMIN")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/marketdata/stream/status"
                        ).hasRole("ADMIN")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/marketdata/stream/tick/**",
                                "/api/v1/marketdata/stream/ticks"
                        ).hasAnyRole("ADMIN", "TRADER")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/marketdata/history/**"
                        ).hasAnyRole("ADMIN", "TRADER")
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/marketdata/quotes/batch"
                        ).hasAnyRole("ADMIN", "TRADER")
                        // Market instrument registry access

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/market-instruments/*/register"
                        )
                        .hasRole("ADMIN")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/market-instruments",
                                "/api/v1/market-instruments/**"
                        )
                        .hasAnyRole("ADMIN", "TRADER")
                        // Paper trading order placement and cancellation

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/paper-orders",
                                "/api/v1/paper-orders/*/cancel"
                        )
                        .hasRole("TRADER")
                        // Paper order history

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/paper-orders",
                                "/api/v1/paper-orders/**"
                        )
                        .hasRole("TRADER")
                        // Paper trade history

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/paper-trades",
                                "/api/v1/paper-trades/**"
                        )
                        .hasRole("TRADER")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/paper-portfolio/**"
                        ).hasRole("TRADER")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/paper-notifications",
                                "/api/v1/paper-notifications/unread/count"
                        ).hasRole("TRADER")
                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/v1/paper-notifications/*/read",
                                "/api/v1/paper-notifications/read-all"
                        ).hasRole("TRADER")
                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/v1/paper-notifications",
                                "/api/v1/paper-notifications/*"
                        ).hasRole("TRADER")
                        .anyRequest().denyAll())
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(
                                (request, response, error) -> {

                                    response.setStatus(401);
                                    response.setContentType("application/json");

                                    response.getWriter().write(
                                            "{\"status\":401,\"message\":\"Unauthorized\"}");
                                })
                        .accessDeniedHandler(
                                (request, response, error) -> {

                                    response.setStatus(403);
                                    response.setContentType("application/json");

                                    response.getWriter().write(
                                            "{\"status\":403,\"message\":\"Access denied\"}");
                                }))
                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
