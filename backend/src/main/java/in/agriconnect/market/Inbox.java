package in.agriconnect.market;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

// Call inside the transaction which actually changed the state.
@Service
class Inbox {
    private final JdbcClient db;
    Inbox(JdbcClient db) { this.db=db; }

    void send(long id,String message,String route) {
        db.sql("insert into notifications(recipient,message,route) values(?,?,?)")
            .params(id,message,route).update();
    }

    void status(long order,String status) {
        db.sql("""
            insert into notifications(recipient,message,route)
            select customer_id,?,'account/orders/'||public_id from orders where id=?
            """).params("Order update · "+status,order).update();
    }
}
