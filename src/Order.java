import java.util.ArrayList;
import java.util.List;

public class Order {
    // Store a snapshot so future edits or deletions cannot change an old bill.
    public static class Item {
        private final String name;
        private final Farmer farmer;
        private final int price;
        private final int quantity;
        private final int photo;

        public Item(Product product, int quantity) {
            name = product.getName();
            farmer = product.getFarmer();
            price = product.getPrice();
            photo = product.getPhoto();
            this.quantity = quantity;
        }

        public String getName() { return name; }
        public Farmer getFarmer() { return farmer; }
        public int getPrice() { return price; }
        public int getQuantity() { return quantity; }
        public int getPhoto() { return photo; }
        public long subtotal() { return (long) price * quantity; }
    }

    private final String id;
    private final String customer;
    private final List<Item> items;

    public Order(int number, Customer buyer, List<Item> items) {
        id = "AG-" + number;
        customer = buyer.getName();
        this.items = List.copyOf(items);
    }

    public String getId() { return id; }
    public String getCustomer() { return customer; }

    // Farmer ID zero means the combined view for all demo farmers.
    public List<Item> itemsFor(int farmerId) {
        List<Item> result = new ArrayList<>();
        for (Item item : items) {
            if (farmerId == 0 || item.getFarmer().getId() == farmerId) {
                result.add(item);
            }
        }
        return result;
    }

    public long totalFor(int farmerId) {
        long sum = 0;
        for (Item item : itemsFor(farmerId)) {
            sum += item.subtotal();
        }
        return sum;
    }
}
