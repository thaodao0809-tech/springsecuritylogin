package vn.edu.hcmute.uteshop;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RegistrationForm {
    @NotBlank(message = "Nhập tên đăng nhập.")
    @Pattern(regexp = "[A-Za-z0-9._-]{3,50}", message = "Dùng 3–50 ký tự: chữ, số, dấu chấm, gạch dưới hoặc gạch ngang.")
    private String username;

    @NotBlank(message = "Nhập email.")
    @Email(message = "Email không hợp lệ.")
    @Size(max = 150, message = "Email tối đa 150 ký tự.")
    private String email;

    @NotBlank(message = "Nhập họ và tên.")
    @Size(max = 120, message = "Họ tên tối đa 120 ký tự.")
    private String fullName;

    @NotBlank(message = "Nhập mật khẩu.")
    @Size(min = 8, max = 72, message = "Mật khẩu cần 8–72 ký tự.")
    private String password;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    Identity identity() { return new Identity(username, email, fullName, null); }
}
