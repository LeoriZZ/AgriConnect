package in.agriconnect.config;

import in.agriconnect.validation.OriginValidator;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.AssertTrue;
import java.util.List;

@Validated
@ConfigurationProperties("app")
public record WebProperties(List<String> origins) {
    public WebProperties {
        origins = origins == null ? List.of() : List.copyOf(origins);
    }

    @AssertTrue(message = "Each CORS origin must be an exact HTTP or HTTPS origin")
    public boolean isOriginListValid() {
        return origins.stream().allMatch(OriginValidator::isValid);
    }
}
