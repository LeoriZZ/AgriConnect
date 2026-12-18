package in.agriconnect.config;

import in.agriconnect.market.AccountStore;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.core.env.Environment;
import in.agriconnect.security.RuntimeMode;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class DemoSeed implements ApplicationRunner {
    private final RuntimeMode access;
    private final JdbcTemplate db;

    private final AccountStore accounts;
    private final PasswordEncoder encoder;
    private final Environment env;

    DemoSeed(RuntimeMode access, JdbcTemplate db, AccountStore accounts, PasswordEncoder encoder, Environment env) {
        this.accounts = accounts;
        this.encoder = encoder;
        this.env = env;
        this.access = access;
        this.db = db;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String schema = db.queryForObject("select current_schema()", String.class);
        boolean lab = access.lab();
        if (lab != (schema != null && schema.matches("agri_lab|it_lab_[0-9a-f]{32}")))
            throw new IllegalStateException("Unexpected database schema.");
        boolean seededLab = Boolean.TRUE.equals(db.queryForObject("select exists(select 1 from lab_marker)",Boolean.class));
        if (!lab && seededLab) throw new IllegalStateException("Writable demo data is development-only.");
        if (lab && !env.getRequiredProperty("spring.datasource.url").startsWith("jdbc:postgresql://127.0.0.1:"))
            throw new IllegalStateException("The writable demo requires a local PostgreSQL server.");
        if (!lab && !access.demo()) {
            if (Boolean.TRUE.equals(db.queryForObject("select exists(select 1 from users where demo)", Boolean.class))) {
                throw new IllegalStateException("Demo records require the isolated local demo mode.");
            }
            return;
        }
        if (!lab && !"agri_demo".equals(schema) && (schema == null || !schema.matches("it_[0-9a-f]{32}"))) {
            throw new IllegalStateException("Run demo mode with DEV_SCHEMA=agri_demo.");
        }
        db.execute("lock table users in share row exclusive mode");
        if (Boolean.TRUE.equals(db.queryForObject("select exists(select 1 from users)", Boolean.class))) {
            if (lab && !seededLab)
                throw new IllegalStateException("Cannot seed an existing database.");
            if (seededLab && db.update("update lab_marker set tagged=true where not tagged")==1) tagCrops();
            return; // Never merge demo accounts into an existing account database.
        }
        new ResourceDatabasePopulator(new ClassPathResource("demo/seed.sql")).execute(db.getDataSource());
        tagCrops();
        if (!lab) return;
        // Convert only brand-new, isolated fixtures to ordinary authenticated principals.
        for (String email : db.queryForList("select email from users where demo", String.class)) {
            String alias = email.substring(0,email.indexOf('@')).replace('-', '_').toUpperCase(java.util.Locale.ROOT);
            db.update("update users set demo=false,password_hash=? where email=?", hash(alias),email);
        }
        db.update("update farmer_profiles set description='Fictional demonstration farm in ' || district || ', Karnataka.'");
        accounts.provisionAdmin("admin@demo.invalid",hash("ADMIN"));
        db.update("insert into lab_marker values(true,true)");
    }

    private void tagCrops() {
        new ResourceDatabasePopulator(new ClassPathResource("demo/crops.sql")).execute(db.getDataSource());
    }

    private String hash(String alias) {
        String secret = env.getRequiredProperty("LAB_" + alias);
        if (secret.length() < 20 || secret.length() > 128) throw new IllegalStateException("Invalid lab credential");
        return encoder.encode(secret);
    }
}
