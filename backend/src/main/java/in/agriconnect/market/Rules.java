package in.agriconnect.market;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import static in.agriconnect.market.MarketApi.*;
import static in.agriconnect.market.MarketException.*;

final class Rules {
    private Rules() {}

    static void measurement(Unit unit, BigDecimal quantity) {
        if (unit != Unit.KG && quantity.stripTrailingZeros().scale() > 0) {
            throw invalid("Pieces and bunches require whole quantities.");
        }
    }

    static void checkPurchase(Product product, BigDecimal quantity) {
        measurement(product.unit, quantity);
        if (quantity.signum() <= 0) throw invalid("Quantity must be positive.");
        if (!product.available() || product.inventory.availableQty.compareTo(quantity) < 0) {
            throw conflict("Insufficient available stock for " + product.name + ".");
        }
    }

    static BigDecimal subtotal(BigDecimal price, BigDecimal quantity) {
        BigDecimal value = price.multiply(quantity).setScale(2, RoundingMode.HALF_UP);
        if (value.signum() == 0) throw invalid("Line amount must be at least one paisa.");
        return checkAmount(value);
    }

    static BigDecimal checkAmount(BigDecimal value) {
        if (value.compareTo(new BigDecimal("999999999999.99")) > 0) throw invalid("Order value exceeds the limit.");
        return value;
    }

    static void transition(Status from, Status to) {
        boolean allowed = switch (from) {
            case PENDING -> to == Status.CONFIRMED || to == Status.CANCELLED;
            case CONFIRMED -> to == Status.PREPARING || to == Status.CANCELLED;
            case PREPARING -> to == Status.SHIPPED || to == Status.CANCELLED;
            case SHIPPED -> to == Status.DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
        if (!allowed) throw conflict("Cannot change " + from + " to " + to + ".");
    }

    static Status overall(List<OrderLine> lines) {
        return lines.stream().map(OrderLine::status).filter(s -> s != Status.CANCELLED)
                .min(Status::compareTo).orElse(Status.CANCELLED);
    }
}
