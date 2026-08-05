package com.aitestpilot.workbench.security;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextPersistenceFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;

@Configuration
@EnableWebSecurity
public class SecurityConfiguration {
    @Bean
    @ConditionalOnProperty(name = "aitestpilot.security.enabled", havingValue = "true", matchIfMissing = true)
    public SecurityFilterChain enabledSecurityFilterChain(HttpSecurity http,
            SessionUserRefreshFilter sessionUserRefreshFilter,
            JsonAuthenticationEntryPoint authenticationEntryPoint,
            JsonAccessDeniedHandler accessDeniedHandler) throws Exception {
        http.cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf.csrfTokenRepository(csrfTokenRepository()))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeRequests(authorization -> authorization
                    .antMatchers("/api/auth/csrf", "/api/auth/login", "/api/auth/logout").permitAll()
                    .antMatchers("/api/auth/me", "/artifacts/**").authenticated()

                    .antMatchers(HttpMethod.GET, "/api/settings/ai-provider")
                    .hasAnyAuthority("menu.recording.view", "menu.settings.view")
                    .antMatchers(HttpMethod.HEAD, "/api/settings/ai-provider")
                    .hasAnyAuthority("menu.recording.view", "menu.settings.view")
                    .antMatchers(HttpMethod.PUT, "/api/settings/ai-provider")
                    .hasAuthority("action.settings.manage")
                    .antMatchers(HttpMethod.POST, "/api/scenarios/*/run")
                    .hasAuthority("action.execution.run")
                    .antMatchers(HttpMethod.POST, "/api/reports/export")
                    .hasAuthority("action.report.export")

                    .antMatchers(HttpMethod.POST, "/api/recordings/**", "/api/ai-recordings/**",
                            "/api/dsl-scripts/**").hasAuthority("action.recording.manage")
                    .antMatchers(HttpMethod.PUT, "/api/recordings/**", "/api/ai-recordings/**",
                            "/api/dsl-scripts/**").hasAuthority("action.recording.manage")
                    .antMatchers(HttpMethod.DELETE, "/api/recordings/**", "/api/ai-recordings/**",
                            "/api/dsl-scripts/**").hasAuthority("action.recording.manage")
                    .antMatchers(HttpMethod.POST, "/api/scenarios/**", "/api/assertions/**")
                    .hasAuthority("action.scenario.manage")
                    .antMatchers(HttpMethod.PUT, "/api/scenarios/**", "/api/assertions/**")
                    .hasAuthority("action.scenario.manage")
                    .antMatchers(HttpMethod.DELETE, "/api/scenarios/**", "/api/assertions/**")
                    .hasAuthority("action.scenario.manage")
                    .antMatchers(HttpMethod.POST, "/api/data-management/**", "/api/test-applications/**",
                            "/api/execution-environments/**", "/api/test-accounts/**", "/api/environments/**",
                            "/api/datasets/**", "/api/mock-rules/**", "/api/auth-states/**",
                            "/api/script-variables/**").hasAuthority("action.data.manage")
                    .antMatchers(HttpMethod.PUT, "/api/data-management/**", "/api/test-applications/**",
                            "/api/execution-environments/**", "/api/test-accounts/**", "/api/environments/**",
                            "/api/datasets/**", "/api/mock-rules/**", "/api/auth-states/**",
                            "/api/script-variables/**").hasAuthority("action.data.manage")
                    .antMatchers(HttpMethod.DELETE, "/api/data-management/**", "/api/test-applications/**",
                            "/api/execution-environments/**", "/api/test-accounts/**", "/api/environments/**",
                            "/api/datasets/**", "/api/mock-rules/**", "/api/auth-states/**",
                            "/api/script-variables/**").hasAuthority("action.data.manage")
                    .antMatchers(HttpMethod.POST, "/api/execution-tasks/**", "/api/healing-records/**",
                            "/api/healing/**").hasAuthority("action.execution.run")
                    .antMatchers(HttpMethod.PUT, "/api/execution-tasks/**", "/api/healing-records/**",
                            "/api/healing/**").hasAuthority("action.execution.run")
                    .antMatchers(HttpMethod.DELETE, "/api/execution-tasks/**", "/api/healing-records/**",
                            "/api/healing/**").hasAuthority("action.execution.run")
                    .antMatchers(HttpMethod.POST, "/api/platform-users/**", "/api/platform-roles/**",
                            "/api/platform-permissions/**", "/api/user-management/**")
                    .hasAuthority("action.users.manage")
                    .antMatchers(HttpMethod.PUT, "/api/platform-users/**", "/api/platform-roles/**",
                            "/api/platform-permissions/**", "/api/user-management/**")
                    .hasAuthority("action.users.manage")
                    .antMatchers(HttpMethod.DELETE, "/api/platform-users/**", "/api/platform-roles/**",
                            "/api/platform-permissions/**", "/api/user-management/**")
                    .hasAuthority("action.users.manage")
                    .antMatchers(HttpMethod.POST, "/api/settings/**").hasAuthority("action.settings.manage")
                    .antMatchers(HttpMethod.PUT, "/api/settings/**").hasAuthority("action.settings.manage")
                    .antMatchers(HttpMethod.DELETE, "/api/settings/**").hasAuthority("action.settings.manage")

                    .antMatchers(HttpMethod.GET, "/api/workbench/**").hasAuthority("menu.dashboard.view")
                    .antMatchers(HttpMethod.HEAD, "/api/workbench/**").hasAuthority("menu.dashboard.view")
                    .antMatchers(HttpMethod.GET, "/api/recordings/**", "/api/ai-recordings/**",
                            "/api/dsl-scripts/**").hasAuthority("menu.recording.view")
                    .antMatchers(HttpMethod.HEAD, "/api/recordings/**", "/api/ai-recordings/**",
                            "/api/dsl-scripts/**").hasAuthority("menu.recording.view")
                    .antMatchers(HttpMethod.GET, "/api/scenarios/**", "/api/assertions/**")
                    .hasAuthority("menu.scenario.view")
                    .antMatchers(HttpMethod.HEAD, "/api/scenarios/**", "/api/assertions/**")
                    .hasAuthority("menu.scenario.view")
                    .antMatchers(HttpMethod.GET, "/api/data-management/**", "/api/test-applications/**",
                            "/api/execution-environments/**", "/api/test-accounts/**", "/api/environments/**",
                            "/api/datasets/**", "/api/mock-rules/**", "/api/auth-states/**",
                            "/api/script-variables/**").hasAuthority("menu.data.view")
                    .antMatchers(HttpMethod.HEAD, "/api/data-management/**", "/api/test-applications/**",
                            "/api/execution-environments/**", "/api/test-accounts/**", "/api/environments/**",
                            "/api/datasets/**", "/api/mock-rules/**", "/api/auth-states/**",
                            "/api/script-variables/**").hasAuthority("menu.data.view")
                    .antMatchers(HttpMethod.GET, "/api/execution-tasks/**", "/api/healing-records/**",
                            "/api/healing/**").hasAuthority("menu.execution.view")
                    .antMatchers(HttpMethod.HEAD, "/api/execution-tasks/**", "/api/healing-records/**",
                            "/api/healing/**").hasAuthority("menu.execution.view")
                    .antMatchers(HttpMethod.GET, "/api/reports/**").hasAuthority("menu.report.view")
                    .antMatchers(HttpMethod.HEAD, "/api/reports/**").hasAuthority("menu.report.view")
                    .antMatchers(HttpMethod.GET, "/api/user-management/**", "/api/platform-users/**",
                            "/api/platform-roles/**", "/api/platform-permissions/**")
                    .hasAuthority("menu.users.view")
                    .antMatchers(HttpMethod.HEAD, "/api/user-management/**", "/api/platform-users/**",
                            "/api/platform-roles/**", "/api/platform-permissions/**")
                    .hasAuthority("menu.users.view")
                    .antMatchers(HttpMethod.GET, "/api/settings/**").hasAuthority("menu.settings.view")
                    .antMatchers(HttpMethod.HEAD, "/api/settings/**").hasAuthority("menu.settings.view")
                    .antMatchers("/api/**").authenticated()
                    .anyRequest().permitAll())
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable);
        http.addFilterAfter(sessionUserRefreshFilter, SecurityContextPersistenceFilter.class);
        return http.build();
    }

    @Bean
    @ConditionalOnProperty(name = "aitestpilot.security.enabled", havingValue = "false")
    public SecurityFilterChain disabledSecurityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(authorization -> authorization.anyRequest().permitAll())
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable);
        return http.build();
    }

    @Bean
    public SessionAuthenticationStrategy sessionAuthenticationStrategy() {
        return new ChangeSessionIdAuthenticationStrategy();
    }

    @Bean
    public UserDetailsService userDetailsService() {
        return username -> {
            throw new UsernameNotFoundException("Password authentication is handled by AuthenticationService");
        };
    }

    private CookieCsrfTokenRepository csrfTokenRepository() {
        CookieCsrfTokenRepository repository = new CookieCsrfTokenRepository();
        repository.setCookieHttpOnly(true);
        repository.setCookiePath("/");
        return repository;
    }

    private CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(Arrays.asList("http://127.0.0.1:*", "http://localhost:*"));
        configuration.setAllowedMethods(Arrays.asList(HttpMethod.GET.name(), HttpMethod.POST.name(), HttpMethod.PUT.name(),
                HttpMethod.DELETE.name(), HttpMethod.OPTIONS.name()));
        configuration.setAllowedHeaders(Arrays.asList("Content-Type", "X-XSRF-TOKEN", "X-CSRF-TOKEN"));
        configuration.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
