import java.util.List;
import java.util.StringJoiner;

// A small, write-only JSON formatter for our own response fields.
public class Json {
    public static String quote(String text) {
        StringBuilder result = new StringBuilder("\"");
        for (char c : text.toCharArray()) {
            if (c == '"' || c == '\\') result.append('\\');
            if (c < 32) result.append(String.format("\\u%04x", (int) c));
            else result.append(c);
        }
        return result.append('"').toString();
    }

    // Dynamic dispatch calls the appropriate overridden getRole() on either subclass.
    private static String user(User user) {
        return "\"id\":" + user.getId() + ",\"name\":" + quote(user.getName())
                + ",\"role\":" + quote(user.getRole());
    }

    private static String product(Product p, Cart cart) {
        return "{\"id\":" + p.getId() + ",\"name\":" + quote(p.getName())
                + ",\"category\":" + quote(p.getCategory()) + ",\"photo\":" + p.getPhoto()
                + ",\"farmer\":" + p.getFarmer().getId() + ",\"price\":" + p.getPrice()
                + ",\"stock\":" + p.getStock() + ",\"quantity\":" + cart.quantity(p.getId())
                + ",\"subtotal\":" + cart.subtotal(p) + "}";
    }

    public static String order(Order order, int farmerId) {
        StringJoiner items = new StringJoiner(",", "[", "]");
        for (Order.Item item : order.itemsFor(farmerId)) {
            items.add("{\"name\":" + quote(item.getName()) + ",\"quantity\":" + item.getQuantity()
                    + ",\"price\":" + item.getPrice() + ",\"photo\":" + item.getPhoto()
                    + ",\"farmer\":" + item.getFarmer().getId() + ",\"subtotal\":" + item.subtotal() + "}");
        }
        return "{\"id\":" + quote(order.getId()) + ",\"customer\":" + quote(order.getCustomer())
                + ",\"items\":" + items + ",\"total\":" + order.totalFor(farmerId) + "}";
    }

    public static String state(Marketplace market, List<Product> matches, int farmerId, boolean dashboard) {
        Customer customer = market.getCustomer();
        Cart cart = customer.getCart();
        StringJoiner farmers = new StringJoiner(",", "[", "]");
        for (Farmer farmer : market.getFarmers()) {
            farmers.add("{" + user(farmer) + ",\"location\":" + quote(farmer.getLocation()) + "}");
        }
        StringJoiner categories = new StringJoiner(",", "[", "]");
        for (String category : Product.CATEGORIES) categories.add(quote(category));

        StringJoiner products = new StringJoiner(",", "[", "]");
        for (Product p : matches) products.add(product(p, cart));

        StringJoiner items = new StringJoiner(",", "[", "]");
        for (int id : cart.productIds()) items.add(product(market.findProduct(id), cart));

        StringJoiner orders = new StringJoiner(",", "[", "]");
        if (dashboard) {
            for (Order order : market.getOrders()) {
                if (!order.itemsFor(farmerId).isEmpty()) orders.add(order(order, farmerId));
            }
        }
        return "{\"customer\":{" + user(customer) + "},\"categories\":" + categories
                + ",\"farmers\":" + farmers + ",\"products\":" + products + ",\"orders\":" + orders
                + ",\"cart\":" + items + ",\"count\":" + cart.count() + ",\"total\":" + market.cartTotal() + "}";
    }
}
