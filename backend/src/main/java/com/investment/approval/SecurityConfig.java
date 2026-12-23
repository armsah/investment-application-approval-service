package com.investment.approval;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

import jakarta.servlet.DispatcherType;

@Configuration
@EnableMethodSecurity
class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService users(
            PasswordEncoder encoder,
            @Value("${demo.password}") String password) {

        String hash = encoder.encode(password);

        return new InMemoryUserDetailsManager(
            User.withUsername("requester1")
                .password(hash).roles("REQUESTER").build(),
            User.withUsername("requester2")
                .password(hash).roles("REQUESTER").build(),
            User.withUsername("approver1")
                .password(hash).roles("APPROVER").build(),
            User.withUsername("approver2")
                .password(hash).roles("APPROVER").build(),
            User.withUsername("approver3")
                .password(hash).roles("APPROVER").build(),
            User.withUsername("approver4")
                .password(hash).roles("APPROVER").build()
        );
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http)
            throws Exception {

        return http
            .authorizeHttpRequests(auth -> auth
                .dispatcherTypeMatchers(DispatcherType.ERROR)
                    .permitAll()
                .requestMatchers(HttpMethod.GET,
                    "/api/csrf", "/actuator/health")
                    .permitAll()
                .requestMatchers(HttpMethod.POST, "/api/login")
                    .permitAll()
                .requestMatchers(HttpMethod.POST, "/api/applications")
                    .hasRole("REQUESTER")
                .requestMatchers(HttpMethod.POST,
                    "/api/applications/*/decisions")
                    .hasRole("APPROVER")
                .requestMatchers(HttpMethod.GET, "/actuator/prometheus")
                    .permitAll()
                .requestMatchers("/api/**")
                    .hasAnyRole("REQUESTER", "APPROVER")
                .anyRequest().denyAll())

            .formLogin(login -> login
                .loginProcessingUrl("/api/login")
                .successHandler((req, res, auth) ->
                    res.setStatus(204))
                .failureHandler((req, res, ex) ->
                    res.sendError(401, "Invalid credentials")))

            .logout(logout -> logout
                .logoutUrl("/api/logout")
                .logoutSuccessHandler((req, res, auth) ->
                    res.setStatus(204)))

            .exceptionHandling(errors -> errors
                .authenticationEntryPoint((req, res, ex) ->
                    res.sendError(401))
                .accessDeniedHandler((req, res, ex) ->
                    res.sendError(403)))

            .requestCache(cache -> cache.disable())
            .build();
    }
}