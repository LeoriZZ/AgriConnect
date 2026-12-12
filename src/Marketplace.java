import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Marketplace implements MarketplaceOperations {
    private final List<Farmer> farmers = new ArrayList<>();
    private final List<Product> products = new ArrayList<>();
    private final List<Order> orders = new ArrayList<>();
    private final Customer customer = new Customer(1, "Demo customer");
    private int nextProductId = 1;
    private int nextOrderId = 1001;

    public Marketplace() {
        // Fictional demonstration records. Photo numbers index the local image grid.
        farmers.add(new Farmer(1, "Ramesh Gowda", "Kolar"));
        farmers.add(new Farmer(2, "Lakshmi Devi", "Ramanagara"));
        farmers.add(new Farmer(3, "Manjunath Rao", "Hassan"));
        farmers.add(new Farmer(4, "Savitha Patil", "Mandya"));
        farmers.add(new Farmer(5, "Basavaraj Hegde", "Dharwad"));
        farmers.add(new Farmer(6, "Geetha Shetty", "Mysuru"));

        saveProduct(0, 1, "Farm Tomatoes", "Vegetables", 1, 32, 45);
        saveProduct(0, 2, "Alphonso Mangoes", "Fruits", 2, 120, 28);
        saveProduct(0, 3, "Green Capsicum", "Vegetables", 3, 55, 30);
        saveProduct(0, 4, "Sona Masoori Rice", "Grains", 4, 68, 100);
        saveProduct(0, 5, "Red Onions", "Vegetables", 5, 36, 60);
        saveProduct(0, 6, "Watermelon", "Fruits", 6, 24, 42);
        saveProduct(0, 5, "Toor Dal", "Pulses", 7, 145, 35);
        saveProduct(0, 1, "Fresh Carrots", "Vegetables", 8, 48, 20);
        saveProduct(0, 6, "Yelakki Bananas", "Fruits", 9, 75, 24);
        saveProduct(0, 5, "Whole Wheat", "Grains", 10, 44, 90);
        saveProduct(0, 4, "Green Moong", "Pulses", 11, 110, 25);
        saveProduct(0, 2, "Baby Spinach", "Vegetables", 12, 60, 14);
        saveProduct(0, 3, "Kabuli Chana", "Pulses", 13, 105, 50);
        saveProduct(0, 2, "Pomegranates", "Fruits", 14, 140, 30);
        saveProduct(0, 4, "Finger Millet (Ragi)", "Grains", 15, 52, 70);
        saveProduct(0, 1, "Purple Brinjal", "Vegetables", 16, 38, 32);
    }

    public List<Farmer> getFarmers() { return List.copyOf(farmers); }
    public List<Order> getOrders() { return List.copyOf(orders); }
    public Customer getCustomer() { return customer; }
    public long cartTotal() { return customer.getCart().total(products); }

    private Farmer findFarmer(int id) {
        for (Farmer farmer : farmers) {
            if (farmer.getId() == id) return farmer;
        }
        throw new IllegalArgumentException("Select a listed farmer.");
    }

    public Product findProduct(int id) {
        for (Product product : products) {
            if (product.getId() == id) return product;
        }
        throw new IllegalArgumentException("This product is no longer listed.");
    }

    @Override
    public List<Product> search(String name, String category, int farmerId) {
        List<Product> matches = new ArrayList<>();
        String query = name.strip().toLowerCase(Locale.ROOT);
        for (Product product : products) {
            boolean nameMatch = product.getName().toLowerCase(Locale.ROOT).contains(query);
            boolean categoryMatch = category.isEmpty() || product.getCategory().equals(category);
            boolean farmerMatch = farmerId == 0 || product.getFarmer().getId() == farmerId;
            if (nameMatch && categoryMatch && farmerMatch) {
                matches.add(product);
            }
        }
        return matches;
    }

    @Override
    public Product saveProduct(int id, int farmerId, String name, String category, int photo, int price, int stock) {
        // Validate the entire replacement before making any change to the list.
        Farmer farmer = findFarmer(farmerId);
        int productId = id == 0 ? nextProductId : id;
        Product product = new Product(productId, farmer, name, category, photo, price, stock);
        if (id == 0) {
            products.add(product);
            nextProductId++;
        } else {
            Product old = findProduct(id);
            products.set(products.indexOf(old), product);
        }
        return product;
    }

    @Override
    public void deleteProduct(int id) {
        products.remove(findProduct(id));
        customer.getCart().remove(id);
    }

    public void changeQuantity(int id, String action, int quantity) {
        Product product = findProduct(id);
        Cart cart = customer.getCart();
        int current = cart.quantity(id);
        switch (action) {
            case "increase":
                cart.setQuantity(product, current + 1);
                break;
            case "decrease":
                if (current == 1) cart.remove(id);
                else cart.setQuantity(product, Math.min(current - 1, product.getStock()));
                break;
            case "remove":
                cart.remove(id);
                break;
            case "set":
                cart.setQuantity(product, quantity);
                break;
            default:
                throw new IllegalArgumentException("Unknown cart action.");
        }
    }

    @Override
    public Order placeOrder() {
        Cart cart = customer.getCart();
        if (cart.count() == 0) {
            throw new IllegalArgumentException("Your cart is empty.");
        }

        // First validate ALL items. A failure must leave every stock level intact.
        List<Order.Item> items = new ArrayList<>();
        for (int id : cart.productIds()) {
            Product product = findProduct(id);
            int quantity = cart.quantity(id);
            product.checkQuantity(quantity);
            items.add(new Order.Item(product, quantity));
        }

        Order order = new Order(nextOrderId++, customer, items);
        for (int id : cart.productIds()) {
            Product product = findProduct(id);
            product.setStock(product.getStock() - cart.quantity(id));
        }
        orders.add(0, order);
        cart.clear();
        return order;
    }
}
