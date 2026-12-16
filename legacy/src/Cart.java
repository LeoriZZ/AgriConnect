import java.util.LinkedHashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;

public class Cart {
    // Product ID -> quantity. Using IDs means edits are reflected in the bill.
    private final Map<Integer, Integer> quantities = new LinkedHashMap<>();

    public int quantity(int id) { return quantities.getOrDefault(id, 0); }
    public List<Integer> productIds() { return new ArrayList<>(quantities.keySet()); }

    public void setQuantity(Product product, int kg) {
        product.checkQuantity(kg);
        quantities.put(product.getId(), kg);
    }

    public void remove(int id) { quantities.remove(id); }
    public void clear() { quantities.clear(); }

    public int count() {
        int count = 0;
        for (int kg : quantities.values()) {
            count += kg;
        }
        return count;
    }

    public long subtotal(Product product) {
        return (long) product.getPrice() * quantity(product.getId());
    }

    public long total(Iterable<Product> products) {
        long sum = 0;
        for (Product product : products) {
            sum += subtotal(product);
        }
        return sum;
    }
}
