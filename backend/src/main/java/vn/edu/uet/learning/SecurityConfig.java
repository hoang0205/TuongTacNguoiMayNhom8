package vn.edu.uet.learning;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class SecurityConfig {
    // Stored hashes carry their algorithm prefix ({bcrypt}), so the algorithm can change later without a migration.
    @Bean PasswordEncoder passwordEncoder() { return PasswordEncoderFactories.createDelegatingPasswordEncoder(); }
    @Bean UserDetailsService users(AccountRepository accounts) {
        // A disabled account fails authentication and gets the same 401 as a wrong password.
        return username -> accounts.findByUsername(username)
            .map(a -> User.withUsername(a.username).password(a.passwordHash).roles(a.role).disabled(!a.enabled).build())
            .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy tài khoản."));
    }
    @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http.csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/api/health").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/register").permitAll()
                .requestMatchers("/api/admin/**").hasRole(AdminAccess.ADMIN)
                .anyRequest().authenticated())
            .httpBasic(b -> b.authenticationEntryPoint((req, res, ex) -> {
                res.setStatus(HttpStatus.UNAUTHORIZED.value());
                res.setContentType("application/json;charset=UTF-8");
                res.getWriter().write("{\"message\":\"Tên đăng nhập hoặc mật khẩu không hợp lệ.\"}");
            })).build();
    }
}
