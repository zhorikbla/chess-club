package ru.mirea.chessclub.config;

import ru.mirea.chessclub.security.JwtAuthenticationFilter;
import ru.mirea.chessclub.security.CorrelationIdFilter;
import ru.mirea.chessclub.security.SecurityErrorWriter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final CorrelationIdFilter correlationIdFilter;
    private final SecurityErrorWriter securityErrorWriter;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter,
            CorrelationIdFilter correlationIdFilter,
            SecurityErrorWriter securityErrorWriter
    ) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.correlationIdFilter = correlationIdFilter;
        this.securityErrorWriter = securityErrorWriter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {
        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(
                                (request, response, exception) ->
                                        securityErrorWriter.write(
                                                request,
                                                response,
                                                HttpStatus.UNAUTHORIZED,
                                                "Требуется вход в систему"
                                        )
                        )
                        .accessDeniedHandler(
                                (request, response, exception) ->
                                        securityErrorWriter.write(
                                                request,
                                                response,
                                                HttpStatus.FORBIDDEN,
                                                "Недостаточно прав"
                                        )
                        )
                )
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/login"
                        ).permitAll()
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/refresh",
                                "/api/auth/logout"
                        ).permitAll()
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/auth/me"
                        ).authenticated()
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/change-password"
                        ).authenticated()
                        .requestMatchers("/api/health").permitAll()
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/", "/index.html", "/assets/**", "/favicon.ico").permitAll()
                        .requestMatchers(
                                "/api/admin/users",
                                "/api/admin/users/**"
                        ).hasAuthority("ROLE_ADMIN")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/audit",
                                "/api/audit/**",
                                "/api/admin/audit",
                                "/api/admin/audit/**"
                        ).hasAuthority("ROLE_ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/analytics/**")
                        .hasAnyAuthority("ROLE_EDITOR", "ROLE_ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/references/**")
                        .hasAnyAuthority("ROLE_VIEWER", "ROLE_EDITOR", "ROLE_ADMIN")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/tournaments",
                                "/api/tournaments/**"
                        ).hasAnyAuthority(
                                "ROLE_VIEWER",
                                "ROLE_EDITOR",
                                "ROLE_ADMIN"
                        )
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/tournaments"
                        ).hasAuthority("ROLE_ADMIN")
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/tournaments/**"
                        ).hasAuthority("ROLE_ADMIN")
                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/tournaments/**"
                        ).hasAuthority("ROLE_ADMIN")
                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/tournaments/**"
                        ).hasAuthority("ROLE_ADMIN")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/registrations/mine"
                        ).hasAnyAuthority("ROLE_VIEWER", "ROLE_EDITOR", "ROLE_ADMIN")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/registrations"
                        ).hasAnyAuthority(
                                "ROLE_EDITOR",
                                "ROLE_ADMIN"
                        )
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/registrations/*"
                        ).hasAnyAuthority("ROLE_EDITOR", "ROLE_ADMIN")
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/registrations/bulk/tags",
                                "/api/registrations/bulk",
                                "/api/registrations/*/restore",
                                "/api/registrations/import/preview",
                                "/api/registrations/import/apply"
                        ).hasAnyAuthority("ROLE_EDITOR", "ROLE_ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/registrations/export")
                        .hasAnyAuthority("ROLE_EDITOR", "ROLE_ADMIN")
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/registrations"
                        ).hasAuthority("ROLE_VIEWER")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/registrations/*/notes"
                        ).hasAnyAuthority("ROLE_EDITOR", "ROLE_ADMIN")
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/registrations/*/notes",
                                "/api/registrations/*/tags"
                        ).hasAnyAuthority("ROLE_EDITOR", "ROLE_ADMIN")
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/registrations/*/notes/*"
                        ).hasAnyAuthority("ROLE_EDITOR", "ROLE_ADMIN")
                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/registrations/*/notes/*",
                                "/api/registrations/*/tags/*"
                        ).hasAnyAuthority("ROLE_EDITOR", "ROLE_ADMIN")
                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/registrations/*/status",
                                "/api/registrations/*/archive"
                        ).hasAnyAuthority("ROLE_EDITOR", "ROLE_ADMIN")
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/registrations/*"
                        ).hasAnyAuthority("ROLE_EDITOR", "ROLE_ADMIN")
                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/registrations/*/permanent"
                        ).hasAuthority("ROLE_ADMIN")
                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/registrations/*"
                        ).hasAnyAuthority("ROLE_EDITOR", "ROLE_ADMIN")
                        .anyRequest().denyAll()
                )
                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                )
                .addFilterBefore(
                        correlationIdFilter,
                        JwtAuthenticationFilter.class
                );

        return http.build();
    }
}
