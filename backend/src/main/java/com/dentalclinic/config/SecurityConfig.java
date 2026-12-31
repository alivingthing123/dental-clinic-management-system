package com.dentalclinic.config;

import com.dentalclinic.repository.StaffUserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class SecurityConfig {
    public static final String USER_ID = "clinicUserId";

    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, StaffUserRepository users) throws Exception {
        // Resolve the account on every request so deactivation and role edits take effect immediately.
        OncePerRequestFilter sessionFilter = new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                    FilterChain chain) throws ServletException, IOException {
                var session = request.getSession(false);
                if (session != null && session.getAttribute(USER_ID) instanceof Long id) {
                    users.findById(id).filter(u -> Boolean.TRUE.equals(u.getIsActive())).ifPresent(u -> {
                        var auth = new UsernamePasswordAuthenticationToken(u.getUsername(), null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().getRoleName())));
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    });
                }
                chain.doFilter(request, response);
            }
        };
        http.cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .addFilterBefore(sessionFilter, AnonymousAuthenticationFilter.class)
            .exceptionHandling(errors -> errors
                .authenticationEntryPoint((req, res, ex) -> jsonError(res, 401, "Please sign in to continue."))
                .accessDeniedHandler((req, res, ex) -> jsonError(res, 403, "You do not have permission, or your security token expired.")))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/api/auth/csrf", "/api/auth/status", "/api/auth/setup", "/api/auth/login", "/api/auth/register", "/error").permitAll()
                .requestMatchers("/api/auth/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/staff/doctors").authenticated()
                .requestMatchers("/api/staff/**").hasRole("ADMIN")
                .requestMatchers("/api/invoices/**").hasAnyRole("ADMIN", "RECEPTIONIST")
                .requestMatchers(HttpMethod.GET, "/api/medicines/**", "/api/treatments/**").hasAnyRole("ADMIN", "DOCTOR", "RECEPTIONIST")
                .requestMatchers("/api/medicines/**", "/api/treatments/**").hasRole("ADMIN")
                .requestMatchers("/api/medical-records/**", "/api/patients/*/medical-records").hasRole("DOCTOR")
                .requestMatchers(HttpMethod.DELETE, "/api/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/patients/**", "/api/appointments/**", "/api/queue/**").hasAnyRole("ADMIN", "DOCTOR", "RECEPTIONIST")
                .requestMatchers(HttpMethod.POST, "/api/patients/**", "/api/appointments/**", "/api/queue/**").hasAnyRole("ADMIN", "RECEPTIONIST")
                .requestMatchers(HttpMethod.PUT, "/api/queue/*/start", "/api/queue/*/complete", "/api/appointments/*/complete").hasAnyRole("ADMIN", "DOCTOR")
                .requestMatchers(HttpMethod.PUT, "/api/patients/**").hasAnyRole("ADMIN", "DOCTOR", "RECEPTIONIST")
                .requestMatchers(HttpMethod.PUT, "/api/appointments/**", "/api/queue/**").hasAnyRole("ADMIN", "RECEPTIONIST")
                .requestMatchers(HttpMethod.GET, "/", "/index.html", "/assets/**", "/favicon.svg", "/icons.svg",
                    "/login", "/overview", "/patients", "/patients/**", "/appointments", "/appointments/**",
                    "/queue", "/staff", "/profile", "/medicines", "/treatments", "/invoices",
                    "/medical-records", "/medical-records/**", "/consultations/**").permitAll()
                .anyRequest().denyAll());
        return http.build();
    }

    private void jsonError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"message\":\"" + message + "\"}");
    }

    @Value("${clinic.allowed-origins}")
    private String allowedOrigins;

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        var config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(allowedOrigins.split(",")).map(String::trim).toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        config.setAllowedHeaders(List.of("Content-Type", "X-CSRF-TOKEN"));
        config.setAllowCredentials(true);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}