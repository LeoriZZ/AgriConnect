package in.agriconnect.market;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FactorTest {
    @Test void rfc6238Sha1VectorsWithSixDigits() {
        byte[] seed="12345678901234567890".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        assertEquals("287082",AdminFactors.code(seed,59/30));
        assertEquals("081804",AdminFactors.code(seed,1111111109/30));
        assertEquals("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ",AdminFactors.base32(seed));
        assertThrows(MarketException.class,()->AdminFactors.match(seed,"000000",Long.MAX_VALUE));
    }
}
