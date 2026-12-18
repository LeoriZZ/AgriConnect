package in.agriconnect.market;

import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import static in.agriconnect.market.AccountApi.*;

@Repository
public class AccountStore {
    private final JdbcClient db;

    public AccountStore(JdbcClient db) { this.db = db; }

    /** Console-only provisioning. The insert and its audit row succeed or fail together. */
    @org.springframework.transaction.annotation.Transactional
    public long provisionAdmin(String email, String encodedPassword) {
        long id = create("Administrator",email,null,encodedPassword,Role.ADMIN);
        db.sql("""
                insert into admin_audit(actor_id,action,target_type,target_id,reason)
                values(?,'PROVISION','USER',?,'Local console setup')
                """).params(id,id).update();
        return id;
    }

    record Credentials(long id, Role role, long version, String hash, boolean enabled, boolean verified) {
        @Override public String toString() { return "[credentials]"; }
    }

    Optional<Credentials> credentials(String email) {
        return db.sql("""
                select id,role,auth_version,password_hash,enabled,email_verified_at is not null from users
                where lower(email)=? and not demo and password_hash is not null
                """).param(email).query((rs,n) -> new Credentials(rs.getLong(1), Role.valueOf(rs.getString(2)),
                        rs.getLong(3), rs.getString(4), rs.getBoolean(5),rs.getBoolean(6))).optional();
    }

    public boolean current(long id, String role, long version) {
        return db.sql("""
                select exists(select 1 from users where id=? and role=? and auth_version=?
                              and enabled and not demo and password_hash is not null)
                """).params(id,role,version).query(Boolean.class).single();
    }

    UserView user(long id) {
        return db.sql("""
                select id,full_name,email,phone,role,
                    case when enabled then 'ACTIVE' else 'SUSPENDED' end as status,created_at,email_verified_at is not null as email_verified
                from users where id=? and not demo
                """).param(id).query(UserView.class).optional().orElseThrow(() -> MarketException.missing("Account"));
    }

    void lockFarm(long id) {
        db.sql("select user_id from farmer_profiles where user_id=? for update")
                .param(id).query(Long.class).optional().orElseThrow(() -> MarketException.missing("Farm"));
    }

    long create(String name, String email, String phone, String hash, Role role) {
        return db.sql("""
                insert into users(full_name,email,phone,password_hash,password_changed_at,role,enabled)
                values(?,?,?,?,now(),?,true) on conflict do nothing returning id
                """).param(name).param(email).param(phone).param(hash).param(role.name())
                .query(Long.class).optional().orElseThrow(() -> MarketException.conflict("Account cannot be registered."));
    }

    void createProfile(long id, Role role, String name) {
        if (role == Role.CUSTOMER) {
            db.sql("insert into customer_profiles(user_id,display_name) values(?,?)").params(id,name).update();
        } else if (role == Role.FARMER) {
            db.sql("insert into farmer_profiles(user_id,slug,farm_name,district) values(?,?,?,?)")
                    .params(id,"farm-" + java.util.UUID.randomUUID(),name,"Pending").update();
        }
    }

    void updateProfile(long id, Profile input) {
        db.sql("update users set full_name=?, phone=? where id=?").param(input.fullName().strip())
                .param(input.phone()).param(id).update();
        db.sql("update customer_profiles set display_name=? where user_id=?").params(input.fullName().strip(),id).update();
    }

    @org.springframework.transaction.annotation.Transactional
    public void changePassword(long id, long version, String hash) {
        int changed = db.sql("""
                update users set password_hash=?,password_changed_at=now(),auth_version=auth_version+1
                where id=? and enabled and auth_version=?
                """).params(hash,id,version).update();
        if (changed != 1) throw MarketException.forbidden();
        db.sql("delete from account_links where user_id=? and purpose='reset'").param(id).update();
    }
}
