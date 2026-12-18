package in.agriconnect.config;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProductionDatabaseTest {
    @Test void remoteConnectionsRequireVerifiedTlsBeforeStartup() {
        String url = "jdbc:postgresql://db.invalid:5432/market";
        ProductionDatabase.validate(url+"?sslmode=verify-full&sslrootcert=/run/ca.crt","");
        for (String suffix : new String[]{"","?sslmode=require","?sslmode=disable&sslmode=verify-full",
                "?sslmode=verify-full&user=example","?sslmode=verify-full&sslmode=verify-full"}) {
            var error = assertThrows(IllegalStateException.class,()-> ProductionDatabase.validate(url+suffix,""));
            assertFalse(error.getMessage().contains("db.invalid"));
        }
    }

    @Test void plaintextIsLimitedToLoopbackOnBothSides() {
        String local = "jdbc:postgresql://127.0.0.1:55432/postgres";
        ProductionDatabase.validate(local,"127.0.0.1");
        assertThrows(IllegalStateException.class,()->ProductionDatabase.validate(local,"0.0.0.0"));
    }
}
