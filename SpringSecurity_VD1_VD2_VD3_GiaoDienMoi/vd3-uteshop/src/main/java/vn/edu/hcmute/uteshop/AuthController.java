package vn.edu.hcmute.uteshop;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
class AuthController {
    private static final String REGISTER = "pendingRegistration";
    private static final String RESET = "pendingReset";
    private static final String VERIFIED_RESET = "verifiedReset";

    private final AuthService auth;
    private final OtpMail mail;

    AuthController(AuthService auth, OtpMail mail) {
        this.auth = auth;
        this.mail = mail;
    }

    @GetMapping("/register")
    String registration(Model model) {
        model.addAttribute("registration", new RegistrationForm());
        return "register";
    }

    @PostMapping("/register")
    String register(@Valid @ModelAttribute("registration") RegistrationForm form, BindingResult errors,
                    HttpSession session, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            return "register";
        }
        AuthService.Challenge challenge;
        try {
            challenge = auth.register(form.identity(), form.getPassword());
        } catch (ShopProblem e) {
            errors.reject("register", e.getMessage());
            return "register";
        } catch (DataIntegrityViolationException e) {
            errors.reject("register", "Email hoặc tên đăng nhập đã được sử dụng. Hãy thử lại.");
            return "register";
        }
        session.setAttribute(REGISTER, challenge.flow());
        deliver(challenge, redirect, "Đã gửi mã OTP xác thực đăng ký.");
        return "redirect:/verify-otp";
    }

    @GetMapping("/verify-otp")
    String registrationOtp(HttpSession session, Model model) {
        if (flow(session, REGISTER) == null) {
            return "redirect:/register";
        }
        return otpPage(model, false);
    }

    @PostMapping("/verify-otp")
    String verifyRegistration(@RequestParam(defaultValue = "") String code, HttpSession session, Model model) {
        if (auth.verify(flow(session, REGISTER), OtpPurpose.REGISTER, code.strip())) {
            session.removeAttribute(REGISTER);
            return "redirect:/login?verified";
        }
        model.addAttribute("problem", invalidCode());
        return registrationOtp(session, model);
    }

    @PostMapping("/resend-register-otp")
    String resendRegistration(HttpSession session, RedirectAttributes redirect) {
        return resend(session, REGISTER, OtpPurpose.REGISTER, redirect,
                "redirect:/verify-otp", "Đã yêu cầu gửi mã xác thực mới.");
    }

    @GetMapping("/forgot-password")
    String forgot() {
        return "forgot";
    }

    @PostMapping("/forgot-password")
    String forgot(@RequestParam(defaultValue = "") String email, HttpSession session,
                  Model model, RedirectAttributes redirect) {
        String address = email.strip();
        if (address.length() > 150 || !address.matches("[^@\\s]+@[^@\\s]+[.][^@\\s]+")) {
            model.addAttribute("problem", "Nhập địa chỉ email hợp lệ.");
            return "forgot";
        }
        var challenge = auth.startReset(address);
        session.setAttribute(RESET, challenge.flow());
        session.removeAttribute(VERIFIED_RESET);
        deliver(challenge, redirect, "Nếu có tài khoản hợp lệ, mã xác thực sẽ được gửi qua email.");
        return "redirect:/verify-reset-otp";
    }

    @GetMapping("/verify-reset-otp")
    String resetOtp(HttpSession session, Model model) {
        return flow(session, RESET) == null ? "redirect:/forgot-password" : otpPage(model, true);
    }

    @PostMapping("/verify-reset-otp")
    String verifyReset(@RequestParam(defaultValue = "") String code, HttpSession session, Model model) {
        AuthService.Flow flow = flow(session, RESET);
        if (auth.verify(flow, OtpPurpose.RESET, code.strip())) {
            session.setAttribute(VERIFIED_RESET, flow);
            session.removeAttribute(RESET);
            return "redirect:/reset-password";
        }
        model.addAttribute("problem", invalidCode());
        return resetOtp(session, model);
    }

    @PostMapping("/resend-reset-otp")
    String resendReset(HttpSession session, RedirectAttributes redirect) {
        return resend(session, RESET, OtpPurpose.RESET, redirect, "redirect:/verify-reset-otp",
                "Nếu có tài khoản hợp lệ, mã mới sẽ được gửi qua email.");
    }

    @GetMapping("/reset-password")
    String reset(HttpSession session) {
        return flow(session, VERIFIED_RESET) == null ? "redirect:/forgot-password" : "reset";
    }

    @PostMapping("/reset-password")
    String reset(@RequestParam(defaultValue = "") String password,
                 @RequestParam(defaultValue = "") String confirmation, HttpSession session,
                 Model model, RedirectAttributes redirect) {
        AuthService.Flow flow = flow(session, VERIFIED_RESET);
        if (flow == null) {
            return "redirect:/forgot-password";
        }
        if (!password.equals(confirmation)) {
            model.addAttribute("problem", "Hai mật khẩu không giống nhau.");
            return "reset";
        }
        try {
            if (auth.finishReset(flow, password)) {
                session.removeAttribute(VERIFIED_RESET);
                return "redirect:/login?reset";
            }
        } catch (ShopProblem e) {
            model.addAttribute("problem", e.getMessage());
            return "reset";
        }
        session.removeAttribute(VERIFIED_RESET);
        redirect.addFlashAttribute("problem", "Phiên đổi mật khẩu đã hết hạn. Hãy yêu cầu mã OTP mới.");
        return "redirect:/forgot-password";
    }

    private String resend(HttpSession session, String key, OtpPurpose purpose, RedirectAttributes redirect,
                          String page, String success) {
        try {
            deliver(auth.resend(flow(session, key), purpose), redirect, success);
        } catch (ShopProblem e) {
            redirect.addFlashAttribute("problem", e.getMessage());
        }
        return page;
    }

    private void deliver(AuthService.Challenge challenge, RedirectAttributes redirect, String success) {
        try {
            if (challenge.mail() != null) {
                mail.send(challenge.mail());
            }
            redirect.addFlashAttribute("notice", success);
        } catch (ShopProblem e) {
            if (challenge.mail().purpose() == OtpPurpose.RESET) {
                redirect.addFlashAttribute("notice", success);
            } else {
                redirect.addFlashAttribute("problem", e.getMessage());
            }
        }
    }

    private static AuthService.Flow flow(HttpSession session, String key) {
        return (AuthService.Flow) session.getAttribute(key);
    }

    private static String otpPage(Model model, boolean reset) {
        model.addAttribute("resetFlow", reset);
        return "otp";
    }

    private static String invalidCode() {
        return "Mã OTP sai, đã hết hạn hoặc đã hết lượt thử. Bạn có thể yêu cầu mã mới.";
    }
}
