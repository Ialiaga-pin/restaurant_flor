package cl.mayor.artifact.pos.config;

import cl.mayor.artifact.pos.repositorio.UsuarioRepository;
import cl.mayor.artifact.pos.seguridad.UsuarioActivoFilter;
import cl.mayor.artifact.pos.seguridad.CambioCredencialesFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, UsuarioRepository usuarios) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/ws/**", "/health", "/login", "/css/**", "/js/**", "/favicon.ico").permitAll()
                        .requestMatchers("/mod/**").hasRole("MOD")          // zona exclusiva del MOD
                        .requestMatchers("/camarero/**").hasAnyRole("CAMARERO", "MOD")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .successHandler((request, response, authentication) -> {
                            boolean cambioPendiente = usuarios.findByUsernameIgnoreCase(authentication.getName())
                                    .map(u -> Boolean.TRUE.equals(u.getCambioCredencialesPendiente()))
                                    .orElse(false);
                            String destino = cambioPendiente ? "/perfil?primerIngreso" : "/";
                            response.sendRedirect(request.getContextPath() + destino);
                        })
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll());
        http.addFilterBefore(new UsuarioActivoFilter(usuarios), AuthorizationFilter.class);
        http.addFilterAfter(new CambioCredencialesFilter(usuarios), UsuarioActivoFilter.class);
        return http.build();
    }
}
