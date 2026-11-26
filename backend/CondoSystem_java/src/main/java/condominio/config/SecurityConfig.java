package condominio.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Autenticação HTTP Basic (e-mail + senha) e autorização por perfil.
 * As regras finas por perfil ficam em @PreAuthorize nos controllers.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .cors(Customizer.withDefaults())   // usa o CorsConfigurationSource de WebConfig
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/", "/index.html", "/favicon.ico", "/error").permitAll()
                .requestMatchers("/app/**").permitAll()   // páginas do frontend/ (os dados continuam protegidos)
                .requestMatchers(HttpMethod.OPTIONS, "/api/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/cadastro/morador").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/unidades/publicas").permitAll()
                .anyRequest().authenticated())
            // 401 sem o cabeçalho WWW-Authenticate: evita o pop-up nativo do navegador
            .httpBasic(b -> b.authenticationEntryPoint(
                (req, res, ex) -> res.sendError(401, "Credenciais inválidas ou usuário inativo.")));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
