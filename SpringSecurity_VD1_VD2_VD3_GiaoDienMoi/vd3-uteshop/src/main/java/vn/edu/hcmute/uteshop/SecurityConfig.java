package vn.edu.hcmute.uteshop;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

@Configuration
class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, ShopUserDetailsService users,
                                            PasswordEncoder encoder, AccountRepository accounts) throws Exception {
        var provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        http.authenticationProvider(provider)
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/login", "/css/**", "/images/**",
                        "/error", "/access-denied", "/register", "/verify-otp",
                        "/resend-register-otp", "/forgot-password", "/verify-reset-otp", "/resend-reset-otp",
                        "/reset-password").permitAll()
                .requestMatchers("/users/**", "/dashboard").hasRole("ADMIN")
                .anyRequest().authenticated())
            .formLogin(form -> form.loginPage("/login").loginProcessingUrl("/login")
                .usernameParameter("username")
                .defaultSuccessUrl("/", true).failureUrl("/login?error").permitAll())
            .logout(logout -> logout.logoutUrl("/logout").logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true).deleteCookies("UTESHOP_VD3"))
            .exceptionHandling(errors -> errors.accessDeniedPage("/access-denied"));
        http.addFilterBefore(new CurrentAccountFilter(accounts), AuthorizationFilter.class);
        return http.build();
    }
}
