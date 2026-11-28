package com.ummm.shared.config;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
/** Dev1: TEMP permit-all so the app starts. Replace with JWT filter + @RequirePermission checks (T1, T2). */
@Configuration
public class SecurityConfig {
  @Bean SecurityFilterChain chain(HttpSecurity http) throws Exception {
    http.csrf(c -> c.disable()).authorizeHttpRequests(a -> a.anyRequest().permitAll());
    return http.build();
  }
}
