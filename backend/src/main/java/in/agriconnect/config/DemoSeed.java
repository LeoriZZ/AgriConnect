package in.agriconnect.config;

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

    DemoSeed(RuntimeMode access, JdbcTemplate db) {
        this.access = access;
        this.db = db;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!access.demo()) {
            if (Boolean.TRUE.equals(db.queryForObject("select exists(select 1 from users where demo)", Boolean.class))) {
                throw new IllegalStateException("Demo records require the isolated local demo mode.");
            }
            return;
        }
        String schema = db.queryForObject("select current_schema()", String.class);
        if (!"agri_demo".equals(schema) && (schema == null || !schema.matches("it_[0-9a-f]{32}"))) {
            throw new IllegalStateException("Run demo mode with DEV_SCHEMA=agri_demo.");
        }
        db.execute("lock table users in share row exclusive mode");
        if (Boolean.TRUE.equals(db.queryForObject("select exists(select 1 from users)", Boolean.class))) {
            return; // Never merge demo accounts into an existing account database.
        }
        new ResourceDatabasePopulator(new ClassPathResource("demo/seed.sql")).execute(db.getDataSource());
    }
}
