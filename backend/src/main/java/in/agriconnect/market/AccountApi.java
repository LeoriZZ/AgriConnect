package in.agriconnect.market;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import java.time.Instant;

public final class AccountApi {
    private AccountApi() {}

    public enum Role { CUSTOMER, FARMER, ADMIN }
    public enum RegistrationRole { CUSTOMER, FARMER }
    public enum Verification { PENDING, APPROVED, REJECTED }
    public enum Contact { NONE, PHONE, EMAIL }
    public enum Status { ACTIVE, SUSPENDED }

    public record Register(@NotBlank @Size(max=100) String fullName,
            @NotBlank @Email @Size(max=254) String email,
            @JsonProperty(access=JsonProperty.Access.WRITE_ONLY) @NotBlank @Size(min=15,max=128) String password,
            @JsonProperty(access=JsonProperty.Access.WRITE_ONLY) @NotNull @Size(max=128) String confirmation,
            @Pattern(regexp="[+]?[0-9]{10,15}") String phone, @NotNull RegistrationRole role) {
        public Register { email = normalize(email); }
        @Override public String toString() { return "[registration]"; }
    }

    public record Login(@NotBlank @Size(max=254) String email,
            @JsonProperty(access=JsonProperty.Access.WRITE_ONLY) @NotNull @Size(max=128) String password,
            @Size(max=32) String factor) {
        public Login { email = normalize(email); }
        @Override public String toString() { return "[login]"; }
    }

    public record PasswordChange(
            @JsonProperty(access=JsonProperty.Access.WRITE_ONLY) @NotNull @Size(max=128) String currentPassword,
            @JsonProperty(access=JsonProperty.Access.WRITE_ONLY) @NotBlank @Size(min=15,max=128) String password,
            @JsonProperty(access=JsonProperty.Access.WRITE_ONLY) @NotNull @Size(max=128) String confirmation) {
        @Override public String toString() { return "[password change]"; }
    }

    static String normalize(String email) {
        return email == null ? null : email.strip().toLowerCase(java.util.Locale.ROOT);
    }

    public record Profile(@NotBlank @Size(max=100) String fullName,
                          @Pattern(regexp="[+]?[0-9]{10,15}") String phone) {}
    public record UserView(long id, String fullName, String email, String phone, Role role, Status status,
                           Instant createdAt, boolean emailVerified) {}
    public record AddressInput(@NotBlank @Size(max=100) String recipient, @NotBlank @Size(max=180) String line1,
            @NotBlank @Size(max=80) String city, @NotBlank @Size(max=80) String state,
            @NotNull @Pattern(regexp="[1-9][0-9]{5}") String pin) {}
    public record FarmInput(@NotBlank @Size(max=100) String farmName,
            @NotBlank @Size(max=1200) String description, @NotBlank @Size(max=160) String location,
            @NotBlank @Size(max=80) String city, @NotBlank @Size(max=80) String district,
            @NotBlank @Size(max=80) String state, @NotBlank @Size(max=300) String specialties,
            @NotNull Contact contactPreference, @Size(max=80) String publicName,
            @DecimalMin("-90") @DecimalMax("90") java.math.BigDecimal latitude,
            @DecimalMin("-180") @DecimalMax("180") java.math.BigDecimal longitude) {}
    public record FarmView(long userId, String farmerName, String slug, String farmName, String description,
            String location, String city, String district, String state, String specialties,
            Contact contactPreference, Verification verification, String reason, String publicName,
            java.math.BigDecimal latitude, java.math.BigDecimal longitude) {}
    public record Review(@NotNull Verification decision, @NotBlank @Size(max=500) String reason) {}
    public record StateChange(@NotNull Status status, @NotBlank @Size(max=500) String reason) {}
    public record Moderation(@NotNull Boolean hidden, @NotBlank @Size(max=500) String reason) {}
    public record Publication(@NotNull Boolean published) {}
    public record Metrics(long accounts, long pendingFarms, long listings, long orders,
                          java.math.BigDecimal deliveredValue, long publishedReviews, long hiddenListings,
                          long agreements, long redemptions, long seasonalCrops) {}
    public record Token(String token) {}
}
