package vn.edu.hcmute.uteshop;

import jakarta.mail.MessagingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnExpression("!'${spring.mail.username:}'.isBlank()")
class SmtpOtpMail implements OtpMail {
    private static final Logger log = LoggerFactory.getLogger(SmtpOtpMail.class);

    private final JavaMailSender sender;
    private final String from;

    SmtpOtpMail(JavaMailSender sender, @Value("${app.mail.from:}") String from) {
        this.sender = sender;
        this.from = from == null ? "" : from.strip();
        if (sender instanceof JavaMailSenderImpl implementation) {
            implementation.setUsername(implementation.getUsername().strip());
            // App Password của Gmail thường được dán kèm khoảng trắng: "abcd efgh ijkl mnop".
            if (implementation.getPassword() != null) {
                implementation.setPassword(implementation.getPassword().replace(" ", ""));
            }
            log.info("OTP sẽ được gửi qua SMTP {}:{} bằng tài khoản {}",
                    implementation.getHost(), implementation.getPort(), implementation.getUsername());
        }
    }

    @Override
    public void send(AuthService.Mail mail) {
        try {
            var message = sender.createMimeMessage();
            var data = new MimeMessageHelper(message, "UTF-8");
            data.setFrom(from.isBlank() ? senderAddress() : from);
            data.setTo(mail.email());
            data.setSubject(subject(mail));
            data.setText(content(mail));
            sender.send(message);
            log.info("Đã gửi OTP {} tới {}", mail.purpose(), mail.email());
        } catch (MailException | MessagingException e) {
            log.error("Gửi OTP tới {} thất bại: {}", mail.email(), e.getMessage(), e);
            throw new ShopProblem("Không gửi được email. Kiểm tra cấu hình SMTP rồi thử lại.");
        }
    }

    private String senderAddress() {
        if (sender instanceof JavaMailSenderImpl implementation && implementation.getUsername() != null) {
            return implementation.getUsername();
        }
        throw new ShopProblem("Hãy cấu hình địa chỉ MAIL_FROM.");
    }
}
