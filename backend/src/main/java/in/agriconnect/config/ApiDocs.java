package in.agriconnect.config;

import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.parameters.HeaderParameter;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.security.*;
import io.swagger.v3.oas.models.responses.*;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.*;

@Configuration
@Profile("dev & !prod")
class ApiDocs {
    @Bean
    OpenAPI marketplaceApi() {
        var session = new SecurityScheme().type(SecurityScheme.Type.APIKEY)
                .in(SecurityScheme.In.COOKIE).name("AGRISESSION");
        return new OpenAPI().components(new Components().addSecuritySchemes("session",session))
                .info(new Info().title("AgriConnect · local API").version("v1").description(
                    "Use GET /api/v1/auth/csrf and copy token into X-CSRF-TOKEN for writes. "
                    + "Login sets an HttpOnly session cookie automatically. Refresh the token after login or logout. "
                    + "Admin routes require ADMIN. See API_SPECIFICATION.md for farmer and customer routes."));
    }

    @Bean
    OpenApiCustomizer sessionRequirements() {
        return api -> {
            api.getPaths().addPathItem("/api/v1/auth/logout", new PathItem().post(new Operation()
                    .operationId("logout").addTagsItem("auth-controller")
                    .responses(new ApiResponses().addApiResponse("204",new ApiResponse().description("Session ended")))));
            api.getPaths().forEach((path,item) -> item.readOperationsMap().forEach((method,op) -> {
                if (path.startsWith("/api/v1/me/") || path.startsWith("/api/v1/admin/") ||
                        path.matches("/api/v1/auth/(me|password|logout)")) {
                    op.addSecurityItem(new SecurityRequirement().addList("session"));
                }
                if (method != PathItem.HttpMethod.GET) {
                    op.addParametersItem(new HeaderParameter().name("X-CSRF-TOKEN").required(true)
                            .schema(new StringSchema()).description("Current token from GET /api/v1/auth/csrf"));
                }
            }));
        };
    }
}
