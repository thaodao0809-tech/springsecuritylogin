package vn.edu.hcmute.uteshop;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;


interface AccountRepository extends JpaRepository<Account, Long> {
    @EntityGraph(attributePaths = "role")
    Optional<Account> findByEmail(String email);

    boolean existsByEmail(String email);

    @EntityGraph(attributePaths = "role")
    Optional<Account> findByUsername(String username);
}
