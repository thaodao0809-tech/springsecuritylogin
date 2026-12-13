package vn.edu.hcmute.uteshop;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface AccountRepository extends JpaRepository<Account, Long> {
    @EntityGraph(attributePaths = "role")
    Optional<Account> findByEmail(String email);

    boolean existsByEmail(String email);

    @EntityGraph(attributePaths = "role")
    Optional<Account> findByUsername(String username);

    @Query("select a.id from Account a where a.email = :email")
    Optional<Long> findIdByEmail(@Param("email") String email);

    boolean existsByUsername(String username);

    boolean existsByIdAndVersionAndEnabledTrue(Long id, long version);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.id = :id")
    Optional<Account> lockById(@Param("id") Long id);

    @EntityGraph(attributePaths = "role")
    Page<Account> findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrFullNameContainingIgnoreCase(
            String username, String email, String fullName, Pageable pageable);

    @EntityGraph(attributePaths = "role")
    Optional<Account> findWithRoleById(Long id);

    java.util.List<Account> findAllByOrderByFullNameAscIdAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Role r where r.name = 'ROLE_ADMIN'")
    Optional<Role> lockAdminRole();

    long countByRoleNameAndEnabledTrue(String roleName);
}
