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
public class NotificationController {
    private final JdbcClient db;
    NotificationController(JdbcClient db) { this.db=db; }
    public record Notice(long id,String message,String route,Instant createdAt,boolean seen) {}
    public record Feed(List<Notice> items,long unread,long total) {}

    @GetMapping("/me/notifications")
    public Feed history(@RequestParam(defaultValue="0") int page,
                        @RequestParam(defaultValue="false") boolean countsOnly) {
        if(page<0 || page>100000) throw invalid("Invalid page.");
        long id=Identity.current().id();
        List<Notice> items=countsOnly ? List.of() : db.sql("select id,message,route,created_at,seen from notifications where recipient=? order by id desc limit 10 offset ?")
            .params(id,page*10).query((r,i)->new Notice(r.getLong(1),r.getString(2),r.getString(3),
                r.getTimestamp(4).toInstant(),r.getBoolean(5))).list();
        return db.sql("select count(*) filter(where not seen),count(*) from notifications where recipient=?")
            .param(id).query((r,i)->new Feed(items,r.getLong(1),r.getLong(2))).single();
    }

    @PutMapping("/me/notifications/{id}")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void read(@PathVariable long id) {
        if(db.sql("update notifications set seen=true where recipient=? and id=?")
            .params(Identity.current().id(),id).update()==0) throw missing("Notification");
    }

    @PutMapping("/me/notifications")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void all() {
        db.sql("update notifications set seen=true where recipient=? and not seen").param(Identity.current().id()).update();
    }
}
