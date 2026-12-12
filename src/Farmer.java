public class Farmer extends User {
    private final String location;

    public Farmer(int id, String name, String location) {
        super(id, name);
        this.location = location;
    }

    public String getLocation() { return location; }

    @Override
    public String getRole() { return "Farmer"; }
}
