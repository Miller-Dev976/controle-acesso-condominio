package condominio.config;

import java.nio.file.Path;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Integração com o front-end da pasta frontend/ do repositório.
 *
 * 1) Serve as páginas em http://localhost:8080/app/index.html (mesma origem da API, sem CORS).
 *    A pasta é lida do disco; por padrão ../../frontend relativo à pasta do projeto
 *    (backend/CondoSystem_java). Pode ser trocada em condosystem.frontend-dir.
 * 2) Libera CORS para quem abrir o front por outro servidor local
 *    (ex.: Live Server do VS Code em http://127.0.0.1:5500).
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String frontendDir;

    public WebConfig(@Value("${condosystem.frontend-dir:../../frontend}") String frontendDir) {
        this.frontendDir = frontendDir;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String local = Path.of(frontendDir).toAbsolutePath().normalize().toUri().toString();
        if (!local.endsWith("/")) local += "/";
        registry.addResourceHandler("/app/**").addResourceLocations(local);
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOriginPatterns(List.of("http://localhost:*", "http://127.0.0.1:*"));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cors.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        return source;
    }
}
