package in.agriconnect.config;

import in.agriconnect.security.DemoAccess;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.parameters.HeaderParameter;
import io.swagger.v3.oas.models.media.StringSchema;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("dev & !prod")
class ApiDocs {
    @Bean
    OpenAPI marketplaceApi() {
        return new OpenAPI().info(new Info().title("AgriConnect · local demonstration").version("v1")
                .description("Fictional data. Use buyer-a or buyer-b for shopping and grower-a through grower-f for farm operations."));
    }

    @Bean
    OpenApiCustomizer demoHeader() {
        return api -> api.getPaths().forEach((path, item) -> {
            if (path.startsWith("/api/v1/me/")) {
                item.readOperations().forEach(op -> op.addParametersItem(new HeaderParameter()
                        .name(DemoAccess.HEADER).required(true).schema(new StringSchema())
                        .description("Development fixture alias only")));
            }
        });
    }
}
