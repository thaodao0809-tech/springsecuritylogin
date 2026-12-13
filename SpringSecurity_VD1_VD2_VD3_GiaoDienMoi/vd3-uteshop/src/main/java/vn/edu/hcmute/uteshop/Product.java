package vn.edu.hcmute.uteshop;

import jakarta.persistence.*;
import org.hibernate.annotations.Nationalized;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "products", indexes = @Index(name = "idx_products_user", columnList = "user_id"))
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Version
    private long version;
    @Nationalized @Column(nullable = false, length = 120)
    private String name;
    @Nationalized @Column(length = 1000)
    private String description;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal price;
    @Column(length = 1000)
    private String imageUrl;
    @Column(length = 250)
    private String imageKey;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private Account owner;
    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Product() {}

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public String getImageUrl() { return imageUrl; }
    public String getImageKey() { return imageKey; }
    public Account getOwner() { return owner; }
    public void setOwner(Account owner) { this.owner = owner; }
    public Instant getCreatedAt() { return createdAt; }

    void attach(ImageStore.StoredImage image) {
        imageUrl = image == null ? null : image.url();
        imageKey = image == null ? null : image.key();
    }
}
