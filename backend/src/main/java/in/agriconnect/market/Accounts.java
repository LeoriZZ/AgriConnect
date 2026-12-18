package in.agriconnect.market;

import jakarta.persistence.*;

// Profiles share their primary key with the owning account.
@Entity
@Table(name = "users")
class Account extends RecordTime {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    String email;
    boolean demo;
    boolean enabled;
    String fullName;

    boolean active() { return enabled; }
}

@Entity
@Table(name = "customer_profiles")
class Customer extends RecordTime {
    @Id @Column(name = "user_id")
    Long id;
    @OneToOne(fetch = FetchType.LAZY) @MapsId @JoinColumn(name = "user_id")
    Account user;
    String displayName;
}

@Entity
@Table(name = "farmer_profiles")
class Farmer extends RecordTime {
    @Id @Column(name = "user_id")
    Long id;
    @OneToOne(fetch = FetchType.LAZY) @MapsId @JoinColumn(name = "user_id")
    Account user;
    String slug;
    String farmName;
    String district;
    boolean verified;
    String description;
    String location;
    String city;
    String state;
    String specialties;
    String publicName;
    java.math.BigDecimal latitude, longitude;
    String contactPreference;
    String verificationStatus;
    String verificationReason;
    Long reviewedBy;
    java.time.Instant reviewedAt;
}

@Entity
@Table(name = "addresses")
class Address extends RecordTime {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    Long getId() { return id; }
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id")
    Account owner;
    @Embedded Destination destination;
    boolean isDefault;
    boolean deleted;
}

@Embeddable
class Destination {
    String recipient;
    String line1;
    String city;
    String state;
    String pin;

    Destination copy() {
        var result = new Destination();
        result.recipient = recipient;
        result.line1 = line1;
        result.city = city;
        result.state = state;
        result.pin = pin;
        return result;
    }
}
