package sn.samaouvrier.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String SCHEME_NAME = "bearerAuth";

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Sama Ouvrier API")
                        .description("API REST de la plateforme Sama Ouvrier")
                        .version("1.0.0"))
                // Déclare le schéma Bearer JWT dans la section "Components"
                .components(new Components()
                        .addSecuritySchemes(SCHEME_NAME, new SecurityScheme()
                                .name(SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Coller uniquement le token JWT (sans le préfixe 'Bearer ')")))
                // Applique ce schéma à TOUS les endpoints par défaut
                .addSecurityItem(new SecurityRequirement().addList(SCHEME_NAME));
    }
}
