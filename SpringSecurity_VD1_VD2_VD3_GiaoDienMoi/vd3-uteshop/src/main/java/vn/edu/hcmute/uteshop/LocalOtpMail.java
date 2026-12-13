package vn.edu.hcmute.uteshop;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

/** Dùng khi chưa cấu hình MAIL_USERNAME: ghi thư ra thư mục outbox và in mã OTP ra console. */
@Component
@ConditionalOnExpression("'${spring.mail.username:}'.isBlank()")
class LocalOtpMail implements OtpMail {
    private static final Logger log = LoggerFactory.getLogger(LocalOtpMail.class);

    private final Path directory;

    LocalOtpMail(@Value("${app.outbox.directory}") String directory) {
        this.directory = Path.of(directory);
        log.warn("Chưa cấu hình MAIL_USERNAME/MAIL_PASSWORD: OTP không được gửi email mà ghi vào {} và in ra console.",
                this.directory.toAbsolutePath());
    }

    @Override
    public void send(AuthService.Mail mail) {
        log.warn("[OTP mô phỏng] Gửi tới {} · {} · mã: {}", mail.email(), subject(mail), mail.code());
        try {
            Files.createDirectories(directory);
            Path file = Files.createTempFile(directory, "otp-" + System.currentTimeMillis() + "-", ".txt");
            Files.writeString(file,
                    "To: " + mail.email() + "\nDate: " + Instant.now() + "\nSubject: " + subject(mail)
                            + "\n\n" + content(mail) + "\n");
        } catch (IOException e) {
            throw new ShopProblem("Không ghi được thư mô phỏng. Hãy kiểm tra thư mục outbox.");
        }
    }
}
