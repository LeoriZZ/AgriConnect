import java.util.List;

public interface MarketplaceOperations {
    List<Product> search(String name, String category, int farmerId);
    Product saveProduct(int id, int farmerId, String name, String category, int photo, int price, int stock);
    void deleteProduct(int id);
    Order placeOrder();
}
