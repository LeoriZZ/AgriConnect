package in.agriconnect.market;

import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Single-instance, bounded fixed windows. Reserve before hashing to cover simultaneous attempts. */
@Component
class LoginLimits {
    private static final long WINDOW = 900_000;
    private final Map<String,Integer> attempts = new HashMap<>();
    private final Clock clock = Clock.systemUTC();
    private long expires;

    private void refresh() {
        long now = clock.millis();
        if (now >= expires) {
            attempts.clear();
            expires = now + WINDOW;
        }
    }

    synchronized void link(String ip, String target) {
        refresh();
        if (attempts.size() >= 30000 || attempts.getOrDefault("links:"+ip,0) >= 30
                || attempts.getOrDefault("link:"+target,0) >= 4) throw MarketException.limited();
        attempts.merge("links:"+ip,1,Integer::sum);
        attempts.merge("link:"+target,1,Integer::sum);
    }

    synchronized void registration(String ip) {
        refresh();
        String key = "registration:" + ip;
        if (attempts.size() >= 30000 || attempts.getOrDefault(key,0) >= 30) throw MarketException.limited();
        attempts.merge(key,1,Integer::sum);
    }

    synchronized void reserve(String ip, String email) {
        refresh();
        if (attempts.size() >= 30000 || attempts.getOrDefault("ip:" + ip,0) >= 60
                || attempts.getOrDefault("user:" + email,0) >= 6) throw MarketException.limited();
        attempts.merge("ip:" + ip,1,Integer::sum);
        attempts.merge("user:" + email,1,Integer::sum);
    }

    synchronized void success(String ip, String email) {
        attempts.remove("user:" + email);
        attempts.computeIfPresent("ip:" + ip,(key,n) -> n <= 1 ? null : n-1);
    }
}
