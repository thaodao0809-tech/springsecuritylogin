package vn.edu.hcmute.uteshop;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@Controller
@ControllerAdvice
class PagesController {

    private final DashboardService dashboard;

    PagesController(DashboardService dashboard) {
        this.dashboard = dashboard;
    }
    @ModelAttribute("viewer")
    ShopPrincipal viewer(@AuthenticationPrincipal ShopPrincipal viewer) {
        return viewer;
    }

    @GetMapping("/")
    String home(@AuthenticationPrincipal ShopPrincipal account, Model model) {

        if (account != null) {
            model.addAttribute("summary", dashboard.summary(account));
        }
        return "home";
    }

    @GetMapping("/login")
    String login(@AuthenticationPrincipal ShopPrincipal viewer) {
        return viewer == null ? "login" : "redirect:/";
    }

    @RequestMapping("/access-denied")
    String denied(HttpServletResponse response) {
        response.setStatus(403);
        return "denied";
    }

    @GetMapping("/profile")
    String profile() {
        return "profile";
    }

    @GetMapping("/dashboard")
    String dashboard(@AuthenticationPrincipal ShopPrincipal account, Model model) {
        model.addAttribute("summary", dashboard.summary(account));
        return "dashboard";
    }
}
