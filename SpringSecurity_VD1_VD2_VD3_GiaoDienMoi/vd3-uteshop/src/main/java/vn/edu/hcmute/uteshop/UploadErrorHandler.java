package vn.edu.hcmute.uteshop;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@ControllerAdvice
class UploadErrorHandler {
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    String tooLarge(HttpServletResponse response, Model model) {
        response.setStatus(413);
        model.addAttribute("problem", "Ảnh tối đa 5 MB. Quay lại biểu mẫu và chọn tệp nhỏ hơn.");
        return "upload-error";
    }
}
