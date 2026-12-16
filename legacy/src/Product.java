import java.util.List;

public class Product {
    public static final List<String> CATEGORIES =
            List.of("Vegetables", "Fruits", "Grains", "Pulses");

    private final int id;
    private final Farmer farmer;
    private final String name;
    private final String category;
    private final int photo;
    private int price; // Whole rupees per kg
    private int stock; // Whole kg

    public Product(int id, Farmer farmer, String name, String category, int photo, int price, int stock) {
        if (farmer == null || name == null || name.isBlank() || name.length() > 60) {
            throw new IllegalArgumentException("Choose a farmer and enter a name of 1 to 60 characters.");
        }
        if (!CATEGORIES.contains(category) || photo < 0 || photo > 16) {
            throw new IllegalArgumentException("Choose a valid category and photo.");
        }
        this.id = id;
        this.farmer = farmer;
        this.name = name.strip();
        this.category = category;
        this.photo = photo;
        setPrice(price);
        setStock(stock);
    }

    public void setPrice(int price) {
        if (price < 1 || price > 100000) {
            throw new IllegalArgumentException("Enter a price between ₹1 and ₹1,00,000.");
        }
        this.price = price;
    }

    public void setStock(int stock) {
        if (stock < 0 || stock > 100000) {
            throw new IllegalArgumentException("Stock must be between 0 and 1,00,000 kg.");
        }
        this.stock = stock;
    }

    public void checkQuantity(int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1 kg.");
        }
        if (quantity > stock) {
            throw new IllegalArgumentException(name + " has only " + stock + " kg available.");
        }
    }

    public int getId() { return id; }
    public Farmer getFarmer() { return farmer; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public int getPhoto() { return photo; }
    public int getPrice() { return price; }
    public int getStock() { return stock; }
}
