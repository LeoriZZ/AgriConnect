// Run with java -ea -cp out MarketplaceTest. No test library needed.
public class MarketplaceTest {
    private static int checks;

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
        checks++;
    }

    private static void expectInvalid(Runnable action, String description) {
        try {
            action.run();
            throw new AssertionError(description);
        } catch (IllegalArgumentException expected) {
            check(!expected.getMessage().isEmpty(), description);
        }
    }

    public static void main(String[] args) {
        Marketplace market = new Marketplace();
        Cart cart = market.getCustomer().getCart();
        check(market.search("", "", 0).size() == 16, "Sample records");
        check(market.search(" maNG ", "Fruits", 0).size() == 1, "Search with category");
        check(market.search("mango", "Grains", 0).isEmpty(), "Mismatched category");
        check(market.search("", "Pulses", 0).size() == 3, "Pulses filter");
        check(market.search("", "", 1).size() == 3, "Farmer filter");
        expectInvalid(market::placeOrder, "Empty cart");
        expectInvalid(() -> market.changeQuantity(1, "set", -1), "Negative quantity");
        expectInvalid(() -> market.changeQuantity(1, "set", 0), "Zero quantity");
        expectInvalid(() -> market.changeQuantity(1, "set", 46), "Over stock");
        expectInvalid(() -> market.saveProduct(0, 1, " ", "Fruits", 0, 40, 2), "Blank name");
        expectInvalid(() -> market.saveProduct(0, 1, "Guava", "Fruits", 0, 0, 2), "Invalid price");
        expectInvalid(() -> market.saveProduct(0, 1, "Guava", "Fruits", 0, 40, -1), "Negative stock");
        Product fruit = market.saveProduct(0, 1, "Guava", "Fruits", 0, 40, 2);
        int id = fruit.getId();
        check(market.findProduct(id).getPrice() == 40, "Create product");
        market.changeQuantity(id, "set", 2);
        market.changeQuantity(2, "increase", 0);
        check(market.cartTotal() == 200 && cart.count() == 3, "Cart calculation");
        market.saveProduct(id, 1, "Pink Guava", "Fruits", 0, 45, 1);
        check(market.cartTotal() == 210, "Updated price");
        expectInvalid(market::placeOrder, "Recheck stock at checkout");
        check(market.findProduct(2).getStock() == 28 && cart.count() == 3, "No partial sale");
        market.changeQuantity(id, "decrease", 0);
        Order order = market.placeOrder();
        check(order.totalFor(0) == 165, "Order total");
        check(order.totalFor(1) == 45 && order.totalFor(2) == 120, "Farmer subtotals");
        check(market.findProduct(2).getStock() == 27 && market.findProduct(id).getStock() == 0, "Stock changes");
        check(cart.count() == 0 && market.cartTotal() == 0, "Cart cleared");
        expectInvalid(() -> market.changeQuantity(id, "increase", 0), "Sold out");
        market.saveProduct(id, 1, "Green Guava", "Fruits", 0, 20, 4);
        market.changeQuantity(id, "increase", 0);
        market.deleteProduct(id);
        check(cart.count() == 0 && market.search("guava", "", 0).isEmpty(), "Delete product");
        check(order.itemsFor(1).get(0).getName().equals("Pink Guava") && order.totalFor(1) == 45,
                "Historical order snapshot");
        market.changeQuantity(2, "increase", 0);
        market.changeQuantity(2, "remove", 0);
        check(cart.count() == 0, "Remove item");
        market.changeQuantity(1, "increase", 0);
        check(!market.placeOrder().getId().equals(order.getId()), "Unique IDs");
        check(market.getOrders().size() == 2, "Failed orders not recorded");
        System.out.println(checks + " checks passed.");
    }
}
