package com.fuelstation360.auth;

import com.fuelstation360.auth.mapper.AccessMapper;

import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;

@Configuration
class SecurityConfiguration {
    private static final Logger LOG = LoggerFactory.getLogger(SecurityConfiguration.class);

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, ObjectProvider<AccessMapper> mappers) throws Exception {
        return http
                .requestCache(AbstractHttpConfigurer::disable)
                .addFilterBefore(credentialVersionCheck(mappers), AuthorizationFilter.class)
                .authorizeHttpRequests(access -> access
                        .requestMatchers(HttpMethod.GET, "/api/v1/status", "/api/v1/auth/csrf").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/password/forgot",
                                "/api/v1/auth/password/reset").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/auth/me",
                                "/api/v1/businesses", "/api/v1/businesses/*",
                                "/api/v1/businesses/*/employees",
                                "/api/v1/businesses/*/employees/*").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v1/businesses/*/employees").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/v1/businesses/*/employees/*").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/v1/businesses/*/role-permissions").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/v1/businesses/*/role-permissions/*").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/v1/businesses/*/opening-balances",
                                "/api/v1/businesses/*/opening-balances/eligible-bank-accounts").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/v1/businesses/*/bank-accounts",
                                "/api/v1/businesses/*/bank-accounts/*").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v1/businesses/*/bank-accounts").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/v1/businesses/*/primary-supplier",
                                "/api/v1/businesses/*/suppliers").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v1/businesses/*/suppliers").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/v1/businesses/*/primary-supplier",
                                "/api/v1/businesses/*/suppliers/*").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/v1/businesses/*/bank-accounts/*").authenticated()
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/businesses/*/bank-accounts/*/activate",
                                "/api/v1/businesses/*/bank-accounts/*/deactivate").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/v1/businesses/*/opening-balances",
                                "/api/v1/businesses/*/opening-balances/*").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/v1/businesses/*/equipment").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v1/businesses/*/equipment/*").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/v1/businesses/*/equipment/*/*").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/dealers").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/password").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/v1/dealer/profile").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/v1/dealer/profile").authenticated()
                        .anyRequest().denyAll())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                        .accessDeniedHandler((request, response, denied) -> {
                            LOG.warn("Access denied requestId={} reason={}",
                                    response.getHeader("X-Request-ID"), denied.getClass().getSimpleName());
                            response.setStatus(403);
                        }))
                .formLogin(login -> login
                        .loginPage("/api/v1/auth/login")
                        .loginProcessingUrl("/api/v1/auth/login")
                        .successHandler((request, response, authentication) -> {
                            String mode = request.getParameter("loginMode");
                            SessionUser user = (SessionUser) authentication.getPrincipal();
                            String expected = "APPLICATION_ADMIN".equals(user.userType()) ? "admin" : "other";
                            if (mode != null && !expected.equals(mode)) {
                                LOG.warn("Login rejected requestId={} reason=login_mode_mismatch",
                                        response.getHeader("X-Request-ID"));
                                request.getSession().invalidate();
                                SecurityContextHolder.clearContext();
                                response.setStatus(HttpStatus.UNAUTHORIZED.value());
                                return;
                            }
                            LOG.info("Login succeeded requestId={}", response.getHeader("X-Request-ID"));
                            response.setStatus(HttpStatus.NO_CONTENT.value());
                        })
                        .failureHandler((request, response, failure) -> {
                            LOG.warn("Login failed requestId={} reason={}",
                                    response.getHeader("X-Request-ID"), failure.getClass().getSimpleName());
                            response.setStatus(401);
                        }))
                .logout(logout -> logout
                        .logoutUrl("/api/v1/auth/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                .build();
    }

    private Filter credentialVersionCheck(ObjectProvider<AccessMapper> mappers) {
        return (request, response, chain) -> {
            var authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof SessionUser user) {
                Long version = mappers.getObject().activeCredentialVersion(user.id());
                if (version == null || version != user.credentialVersion()) {
                    new SecurityContextLogoutHandler().logout(
                            (HttpServletRequest) request, (HttpServletResponse) response, authentication);
                }
            }
            chain.doFilter(request, response);
        };
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(ObjectProvider<AccessMapper> mappers) {
        return username -> {
            AccessMapper mapper = mappers.getIfAvailable();
            AccessMapper.Account account = mapper == null ? null : mapper.findAccount(username);
            if (account == null) {
                throw new UsernameNotFoundException("Unknown account");
            }
            return new SessionUser(account);
        };
    }
}
