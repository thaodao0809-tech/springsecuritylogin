package vn.edu.hcmute.uteshop;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface OtpRepository extends JpaRepository<OtpToken, Long> {
    Optional<OtpToken> findByAccountIdAndPurpose(Long accountId, OtpPurpose purpose);
    void deleteByAccountId(Long accountId);
}
