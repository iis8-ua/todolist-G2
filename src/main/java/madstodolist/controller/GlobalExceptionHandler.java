package madstodolist.controller;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ModelAndView imagenDemasiadoGrande(MaxUploadSizeExceededException e) {
        ModelAndView mav = new ModelAndView("error/image");
        mav.addObject("mensaje", "La imagen supera el tamaño máximo permitido (2 MB)");
        return mav;
    }
}