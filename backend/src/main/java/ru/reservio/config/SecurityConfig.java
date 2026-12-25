package ru.reservio.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import ru.reservio.repository.AccountRepository;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class SecurityConfig {
    @Bean
    BCryptPasswordEncoder passwords() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    UserDetailsService accounts(AccountRepository accounts) {
        return login -> accounts.findByLoginAndActiveTrueAndEnterpriseActiveTrue(login)
            .map(account -> User.withUsername(account.getLogin())
                .password(account.getPasswordHash()).roles("ADMIN").build())
            .orElseThrow(() -> new UsernameNotFoundException("Учётная запись не найдена"));
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        // В том числе вход и выход защищены CSRF-токеном, полученным из /api/session.
        return http
            .requestCache(cache -> cache.disable())
            .authorizeHttpRequests(auth -> auth
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.GET, "/api/session").permitAll()
                .anyRequest().authenticated())
            .exceptionHandling(errors -> errors
                .authenticationEntryPoint((req, res, ex) -> res.setStatus(401))
                .accessDeniedHandler((req, res, ex) -> res.setStatus(403)))
            .formLogin(form -> form.loginProcessingUrl("/api/login")
                .successHandler((req, res, user) -> res.setStatus(204))
                .failureHandler((req, res, ex) -> res.setStatus(401)))
            .logout(logout -> logout.logoutUrl("/api/logout")
                .deleteCookies("RESERVIO_SESSION")
                .logoutSuccessHandler((req, res, user) -> res.setStatus(204)))
            .build();
    }
}
