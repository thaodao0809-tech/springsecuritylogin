package vn.edu.hcmute.uteshop;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductView(Long id, String name, String description, BigDecimal price, String imageUrl,
                          Long ownerId, String ownerName, Instant createdAt) {}
