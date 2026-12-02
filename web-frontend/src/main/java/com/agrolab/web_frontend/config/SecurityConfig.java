package com.agrolab.web_frontend.config;

import com.agrolab.web_frontend.client.UsuarioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import java.util.Map;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login", "/css/**", "/js/**", "/img/**").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .csrf(csrf -> csrf.disable())
            .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
            .formLogin(form -> form
                .loginPage("/login")
                .successHandler(customSuccessHandler())
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .permitAll()
            );
        return http.build();
    }

    @Bean
    public AuthenticationSuccessHandler customSuccessHandler() {
        return (request, response, authentication) -> {
            var authorities = authentication.getAuthorities();
            String redirectUrl = authorities.stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")) ? "/admin/dashboard" : "/dashboard";
            response.sendRedirect(redirectUrl);
        };
    }

    /**
     * Codificador de contraseñas: PBKDF2 con sal para las claves guardadas y
     * compatibilidad temporal con credenciales antiguas en texto plano.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new LegacyAwarePasswordEncoder();
    }

    /**
     * Autenticación contra PostgreSQL.
     *
     * - "admin" es la única cuenta de administración en memoria; su contraseña llega por
     *   ADMIN_PASSWORD y, si está vacía, nadie puede entrar como admin.
     * - Cualquier otro usuario se busca en la tabla "usuarios" a través del
     *   microservicio de cultivos, por lo que los agricultores registrados
     *   desde el panel de administración son los únicos que pueden iniciar sesión.
     */
    @Bean
    public UserDetailsService userDetailsService(UsuarioClient usuarioClient,
                                                 PasswordEncoder passwordEncoder,
                                                 @Value("${admin.password}") String adminPassword) {
        return username -> {
            if ("admin".equals(username)) {
                if (adminPassword.isBlank()) {
                    throw new UsernameNotFoundException("ADMIN_PASSWORD no está definida");
                }
                return User.withUsername("admin")
                        .password(passwordEncoder.encode(adminPassword))
                        .roles("ADMIN")
                        .build();
            }

            Map<String, Object> usuario;
            try {
                usuario = usuarioClient.buscarPorUsername(username);
            } catch (Exception e) {
                throw new UsernameNotFoundException("No existe el usuario '" + username + "'", e);
            }
            if (usuario == null || usuario.get("username") == null) {
                throw new UsernameNotFoundException("No existe el usuario '" + username + "'");
            }

            boolean activo = !Boolean.FALSE.equals(usuario.get("activo"))
                    && !"false".equalsIgnoreCase(String.valueOf(usuario.get("activo")));
            if (!activo) {
                throw new UsernameNotFoundException("El usuario '" + username + "' está inactivo");
            }

            String rol = String.valueOf(usuario.getOrDefault("rol", "USER"));
            if (rol.isBlank() || "null".equals(rol)) {
                rol = "USER";
            }
            if (!rol.startsWith("ROLE_")) {
                rol = "ROLE_" + rol;
            }

            return User.withUsername(username)
                    .password(String.valueOf(usuario.get("password")))
                    .authorities(rol)
                    .build();
        };
    }
}
