package in.agriconnect.market;

import org.springframework.http.HttpStatus;

public class MarketException extends RuntimeException {
    private final HttpStatus status;

    private MarketException(HttpStatus status, String detail) {
        super(detail);
        this.status = status;
    }

    public HttpStatus status() { return status; }
    static MarketException invalid(String detail) { return new MarketException(HttpStatus.BAD_REQUEST, detail); }
    static MarketException conflict(String detail) { return new MarketException(HttpStatus.CONFLICT, detail); }
    static MarketException missing(String name) { return new MarketException(HttpStatus.NOT_FOUND, name + " not found."); }
    static MarketException forbidden() { return new MarketException(HttpStatus.FORBIDDEN, "Access denied."); }
    static MarketException unauthorized() {
        return new MarketException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect.");
    }
    static MarketException limited() {
        return new MarketException(HttpStatus.TOO_MANY_REQUESTS, "Too many attempts. Try again in 15 minutes.");
    }
}
