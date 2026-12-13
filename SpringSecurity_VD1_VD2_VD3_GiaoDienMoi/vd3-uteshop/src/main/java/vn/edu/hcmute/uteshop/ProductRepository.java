package vn.edu.hcmute.uteshop;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ProductRepository extends JpaRepository<Product, Long> {
    interface OwnerTotal {
        Long getOwnerId();
        long getAmount();
    }

    @EntityGraph(attributePaths = "owner")
    Optional<Product> findWithOwnerById(Long id);

    @EntityGraph(attributePaths = "owner")
    Page<Product> findByNameContainingIgnoreCase(String keyword, Pageable pageable);

    @EntityGraph(attributePaths = "owner")
    Page<Product> findByOwnerIdAndNameContainingIgnoreCase(Long id, String keyword, Pageable pageable);

    boolean existsByOwnerId(Long ownerId);
    long countByOwnerId(Long ownerId);

    @Query("""
            select p.owner.id as ownerId, count(p) as amount from Product p
            where p.owner.id in :ids group by p.owner.id
            """)
    List<OwnerTotal> totalsByOwner(@Param("ids") Collection<Long> ids);
}
