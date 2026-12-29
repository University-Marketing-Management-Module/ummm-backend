package com.ummm.shared.config;

import com.ummm.shared.security.JwtAuthFilter;
import com.ummm.shared.security.JwtService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.util.List;

/**
 * Dev1: JWT security (SRS 2.6). Public URLs are listed in PUBLIC; everything else needs a valid token.
 * If your module needs another public URL, ask Dev1 to add it here.
 */
@Configuration
public class SecurityConfig {

  private static final String[] PUBLIC = {
          "/error", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**",
          "/api/v1/auth/**", "/api/v1/otp/**", "/api/v1/courses/**",
          "/api/v1/enquiries/duplicate-check", "/api/v1/enquiries/status",
          "/api/v1/enquiries/*/start-application", "/api/v1/chatbot/**",
          "/api/v1/sources", "/api/v1/payments/webhook"
  };

  @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

  /** We log in through AuthService, so Spring's built-in user store stays empty (removes the generated-password warning). */
  @Bean UserDetailsService noBuiltInUsers() {
    return username -> { throw new UsernameNotFoundException(username); };
  }

  @Bean CorsConfigurationSource corsConfigurationSource(
          @Value("${ummm.cors.allowed-origins:http://localhost:3000}") List<String> origins) {
    CorsConfiguration cors = new CorsConfiguration();
    cors.setAllowedOrigins(origins);
    cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    cors.setAllowedHeaders(List.of("*"));
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", cors);
    return source;
  }

  @Bean JwtService jwtService(@Value("${ummm.jwt-secret}") String secret,
                              @Value("${ummm.jwt-access-minutes:60}") long accessMinutes,
                              @Value("${ummm.jwt-refresh-days:7}") long refreshDays) {
    return new JwtService(secret, accessMinutes, refreshDays);
  }

  @Bean SecurityFilterChain chain(HttpSecurity http, JwtService jwtService) throws Exception {
    JwtAuthFilter jwtFilter = new JwtAuthFilter(jwtService);
    http.csrf(c -> c.disable())
            .cors(Customizer.withDefaults())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                    .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/v1/enquiries").permitAll() // public enquiry submission (check API_CONTRACT.md)
                    // Guest access to the application flow: the application module checks the otpToken or link token itself
                    // (request body, X-Otp-Token or X-Link-Token). Staff with a JWT still work. The document verification
                    // endpoint (PATCH /api/v1/documents/*/verification) is deliberately NOT listed: it stays protected.
                    .requestMatchers(HttpMethod.POST, "/api/v1/applications", "/api/v1/applications/*/submit",
                            "/api/v1/applications/*/documents").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/v1/applications/*", "/api/v1/applications/*/documents",
                            "/api/v1/documents/*/file").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/v1/drafts/*").permitAll()
                    .requestMatchers(HttpMethod.PUT, "/api/v1/drafts/*").permitAll()
                    .requestMatchers(HttpMethod.PUT, "/api/v1/applications/*", "/api/v1/documents/*").permitAll()
                    // Payment status and option: the payment module checks the link token or OTP token itself (staff with a JWT also work).
                    .requestMatchers(HttpMethod.GET, "/api/v1/applications/*/payment").permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/v1/applications/*/payment/option").permitAll()
                    .requestMatchers(PUBLIC).permitAll()
                    .anyRequest().authenticated())
            .exceptionHandling(e -> e
                    .authenticationEntryPoint((req, res, ex) -> writeError(res, 401, "UNAUTHORIZED", "Authentication is required"))
                    .accessDeniedHandler((req, res, ex) -> writeError(res, 403, "FORBIDDEN", "You do not have permission")))
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
    return http.build();
  }

  private static void writeError(HttpServletResponse res, int status, String code, String message) throws IOException {
    res.setStatus(status);
    res.setContentType("application/json");
    res.getWriter().write("{\"status\":" + status + ",\"code\":\"" + code + "\",\"message\":\"" + message + "\",\"fields\":{}}");  }
}