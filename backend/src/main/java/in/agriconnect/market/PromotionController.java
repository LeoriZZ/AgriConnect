package in.agriconnect.market;

import in.agriconnect.security.Identity;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import static in.agriconnect.market.MarketException.*;

@RestController
@RequestMapping("/api/v1")
@Transactional
public class PromotionController {
    private final Promotions offers;
    PromotionController(Promotions offers) { this.offers=offers; }
    public enum Kind { FIXED, PERCENT }
    public record Code(@NotNull @Pattern(regexp="[A-Z0-9_-]{3,24}") String code) {}
    public record Input(@NotNull @Pattern(regexp="[A-Z0-9_-]{3,24}") String code,@NotNull Kind kind,
        @NotNull @Positive @Digits(integer=12,fraction=2) BigDecimal amount,
        @NotNull @PositiveOrZero @Digits(integer=12,fraction=2) BigDecimal minimum,
        @Positive @Digits(integer=12,fraction=2) BigDecimal cap,
        @NotNull LocalDate starts,@NotNull LocalDate ends,@Min(1) @Max(1000000) int quota) {}
    public record Promotion(Input terms,boolean active,long used) {}
    public record Savings(BigDecimal discount,BigDecimal total) {}

    @GetMapping("/me/promotions")
    public List<Promotion> list() { return offers.mine(); }

    @PostMapping("/me/promotions")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void create(@Valid @RequestBody Input input) { offers.create(input); }

    @PutMapping("/me/promotions/{code}")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void toggle(@PathVariable String code,@RequestParam boolean active) { offers.toggle(code,active); }

    @PostMapping("/me/discount")
    public Savings preview(@Valid @RequestBody Code input) { return offers.preview(input.code()); }
}
