package vn.edu.hcmute.uteshop;

interface OtpMail {
    void send(AuthService.Mail message);

    default String subject(AuthService.Mail message) {
        return message.purpose() == OtpPurpose.REGISTER ? "UTEShop · Xác thực đăng ký" : "UTEShop · Đặt lại mật khẩu";
    }

    default String content(AuthService.Mail message) {
        return "Mã OTP của bạn: " + message.code() + "\nMã có hiệu lực " + message.minutes() + " phút.";
    }
}
