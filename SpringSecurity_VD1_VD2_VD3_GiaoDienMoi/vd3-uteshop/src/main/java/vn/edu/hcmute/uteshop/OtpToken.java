package vn.edu.hcmute.uteshop;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "otp_tokens",
    uniqueConstraints = @UniqueConstraint(name = "uk_otp_account_purpose", columnNames = {"user_id", "purpose"}))
class OtpToken {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private Account account;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private OtpPurpose purpose;

    @Column(nullable = false, length = 36)
    private String nonce;

    @Column(length = 100)
    private String codeHash;

    @Column(nullable = false)
    private Instant issuedAt;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private int attempts;

    @Column
    private Instant verifiedAt;

    protected OtpToken() {}

    OtpToken(Account account, OtpPurpose purpose) {
        this.account = account;
        this.purpose = purpose;
    }

    void issue(String nonce, String hash, Instant issuedAt, Instant expiresAt) {
        this.nonce = nonce;
        this.codeHash = hash;
        this.issuedAt = issuedAt;
        this.expiresAt = expiresAt;
        this.verifiedAt = null;
        this.attempts = 0;
    }

    boolean canSend(Instant now, java.time.Duration delay) {
        return issuedAt == null || !now.isBefore(issuedAt.plus(delay));
    }

    boolean canVerify(String candidateNonce, Instant now, int maxAttempts) {
        return nonce.equals(candidateNonce) && codeHash != null && now.isBefore(expiresAt)
                && attempts < maxAttempts;
    }

    void failedAttempt() { attempts++; }
    String hash() { return codeHash; }

    void verify(Instant now) {
        codeHash = null;
        verifiedAt = now;
    }

    boolean allowsReset(String candidateNonce, Instant now, java.time.Duration ttl) {
        return nonce.equals(candidateNonce) && verifiedAt != null && now.isBefore(verifiedAt.plus(ttl));
    }
}
