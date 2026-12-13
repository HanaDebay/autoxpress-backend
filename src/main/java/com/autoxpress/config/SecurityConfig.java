package com.autoxpress.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

// Two "filter chains": one for the REST API and Swagger, one for the web pages.
// The first chain whose securityMatcher fits the request is used.
// Rules are checked in order and the FIRST match wins, so specific rules come before general ones.
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // BCrypt turns a password into a salted one-way hash. It is slow on purpose, to resist guessing.
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // ---------- Chain 1: the REST API and Swagger (username and password with every request) ----------
    @Bean
    @Order(1)
    public SecurityFilterChain apiFilterChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/api/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html")
                .authorizeHttpRequests(auth -> auth
                        // API documentation: administrators only
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").hasRole("ADMIN")
                        // Imports show purchase costs
                        .requestMatchers("/api/imports", "/api/imports/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/inventory/adjustments").hasRole("ADMIN")
                        // Suppliers, products and the clinic price list: only admins change them
                        .requestMatchers(HttpMethod.POST,
                                "/api/suppliers", "/api/products", "/api/clinic/services").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT,
                                "/api/suppliers/**", "/api/products/**", "/api/clinic/services/**").hasRole("ADMIN")
                        // Deleting: only admins (removing a service line from a clinic job is not matched here)
                        .requestMatchers(HttpMethod.DELETE,
                                "/api/customers/**", "/api/suppliers/**", "/api/products/**",
                                "/api/clinic/services/**").hasRole("ADMIN")
                        // Everything else: any signed-in user
                        .anyRequest().authenticated())
                // HTTP Basic: the caller sends the username and password in a header
                .httpBasic(Customizer.withDefaults())
                // CSRF protects browser sessions that use cookies. These requests carry no session cookie,
                // so they cannot be forged by another website, and CSRF protection is switched off here only.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        return http.build();
    }

    // ---------- Chain 2: the web pages (login form and a session) ----------
    @Bean
    @Order(2)
    public SecurityFilterChain webFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                        // Public: the login page, the error page and the static files
                        .requestMatchers("/", "/login", "/error", "/css/**", "/js/**", "/images/**", "/favicon.ico")
                        .permitAll()
                        .requestMatchers("/users", "/users/**").hasRole("ADMIN")
                        .requestMatchers("/imports", "/imports/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/inventory/adjustments").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/suppliers", "/suppliers/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/products", "/products/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/clinic/services", "/clinic/services/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/customers/*/delete").hasRole("ADMIN")
                        // Everything else (viewing, and the daily work): any signed-in user
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/dashboard")
                        .permitAll())
                // Logout must be a POST (with a CSRF token), so another website cannot sign you out
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll());
        // CSRF protection stays ON for the pages: every form gets a hidden token automatically (th:action)
        return http.build();
    }
}