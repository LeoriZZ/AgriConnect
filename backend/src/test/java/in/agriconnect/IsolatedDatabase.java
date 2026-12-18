package in.agriconnect;

import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Each test JVM runs migrations in a new PostgreSQL schema, isolated from public. */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
abstract class IsolatedDatabase {
    static final String SCHEMA = "it_" + UUID.randomUUID().toString().replace("-", "");

    @DynamicPropertySource
    static void isolated(DynamicPropertyRegistry properties) {
        properties.add("IMAGE_STORAGE", () -> "local");
        properties.add("IMAGE_DIR", () -> "target/test-images/" + SCHEMA);
        properties.add("spring.flyway.schemas", () -> SCHEMA);
        properties.add("spring.datasource.hikari.connection-init-sql", () -> "set search_path to " + SCHEMA);
    }

    @AfterAll
    static void discardTestSchema(@Autowired JdbcTemplate db) {
        if (!SCHEMA.matches("it_[0-9a-f]{32}") ||
                !SCHEMA.equals(db.queryForObject("select current_schema()", String.class))) {
            throw new IllegalStateException("Unexpected test schema");
        }
        db.execute("drop schema " + SCHEMA + " cascade");
    }
}
