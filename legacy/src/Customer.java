public class Customer extends User {
    private final Cart cart = new Cart();

    public Customer(int id, String name) {
        super(id, name);
    }

    public Cart getCart() { return cart; }

    @Override
    public String getRole() { return "Customer"; }
}
