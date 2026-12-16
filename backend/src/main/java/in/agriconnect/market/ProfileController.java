package in.agriconnect.market;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import static in.agriconnect.market.AccountApi.*;
import static in.agriconnect.market.MarketApi.AddressView;

@RestController
@RequestMapping("/api/v1/me")
public class ProfileController {
    private final ProfileService service;
    ProfileController(ProfileService service) { this.service = service; }

    @PostMapping("/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public AddressView add(@Valid @RequestBody AddressInput input) { return service.save(null,input); }

    @PutMapping("/addresses/{id}")
    public AddressView edit(@PathVariable long id,@Valid @RequestBody AddressInput input) {
        return service.save(id,input);
    }

    @PutMapping("/addresses/{id}/default")
    public AddressView select(@PathVariable long id) { return service.select(id); }

    @DeleteMapping("/addresses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) { service.remove(id); }

    @GetMapping("/farm")
    public FarmView farm() { return service.farm(); }

    @PutMapping("/farm")
    public FarmView update(@Valid @RequestBody FarmInput input) { return service.edit(input); }
}
