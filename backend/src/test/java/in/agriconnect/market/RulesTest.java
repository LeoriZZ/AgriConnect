package in.agriconnect.market;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static in.agriconnect.market.MarketApi.*;
import static in.agriconnect.market.MarketApi.Status.*;
import static org.junit.jupiter.api.Assertions.*;

class RulesTest {
    @Test void roundsHalfUpOncePerLine() {
        assertEquals(new BigDecimal("10.01"), Rules.subtotal(new BigDecimal("20.01"), new BigDecimal("0.500")));
        assertThrows(MarketException.class, () -> Rules.subtotal(new BigDecimal("0.01"), new BigDecimal("0.001")));
        assertThrows(MarketException.class, () -> Rules.checkAmount(new BigDecimal("1000000000000")));
    }

    @Test void wholeUnits() {
        Rules.measurement(Unit.PIECE, new BigDecimal("2.000"));
        Rules.measurement(Unit.KG, new BigDecimal("0.125"));
        assertThrows(MarketException.class, () -> Rules.measurement(Unit.BUNCH, new BigDecimal("1.01")));
    }

    @Test void allStatusEdges() {
        for (var from : Status.values()) {
            for (var to : Status.values()) {
                boolean progress = from == PENDING && to == CONFIRMED || from == CONFIRMED && to == PREPARING
                        || from == PREPARING && to == SHIPPED || from == SHIPPED && to == DELIVERED;
                boolean cancel = to == CANCELLED && (from == PENDING || from == CONFIRMED || from == PREPARING);
                if (progress || cancel) Rules.transition(from, to);
                else assertThrows(MarketException.class, () -> Rules.transition(from, to));
            }
        }
    }
}
