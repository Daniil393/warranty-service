package com.warranty.api_gateway.web;

import com.warranty.contracts.service.BusinessException;
import com.warranty.contracts.service.NotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@ControllerAdvice
public class WebExceptionHandler {
    @ExceptionHandler(NotFoundException.class)
    public String notFound(NotFoundException exception, HttpServletResponse response, Model model) {
        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        model.addAttribute("error", exception.getMessage());
        return "error";
    }

    @ExceptionHandler(BusinessException.class)
    public String businessError(BusinessException exception, HttpServletResponse response, Model model) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        model.addAttribute("error", exception.getMessage());
        return "error";
    }

    @ExceptionHandler(AccessDeniedException.class)
    public String accessDenied(AccessDeniedException exception, HttpServletResponse response, Model model) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        model.addAttribute("error", exception.getMessage());
        return "error";
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String uploadLimit(HttpServletResponse response, Model model) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        model.addAttribute("error", "Размер файла не должен превышать 5 МБ");
        return "error";
    }

    @ExceptionHandler(RestClientResponseException.class)
    public String remoteError(RestClientResponseException exception, HttpServletResponse response, Model model) {
        response.setStatus(exception.getStatusCode().value());
        model.addAttribute("error", extractError(exception.getResponseBodyAsString()));
        return "error";
    }

    @ExceptionHandler(RestClientException.class)
    public String unavailable(RestClientException exception, HttpServletResponse response, Model model) {
        response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        model.addAttribute("error", "Один из сервисов временно недоступен. Повторите операцию позже");
        return "error";
    }

    static String extractError(String body) {
        if (body == null) return "Удалённый сервис отклонил операцию";
        String marker = "\"error\":\"";
        int start = body.indexOf(marker);
        if (start < 0) return "Удалённый сервис отклонил операцию";
        start += marker.length();
        int end = body.indexOf('"', start);
        return end < 0 ? "Удалённый сервис отклонил операцию" : body.substring(start, end);
    }
}
