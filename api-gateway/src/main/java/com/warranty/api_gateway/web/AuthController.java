package com.warranty.api_gateway.web;

import com.warranty.contracts.service.BusinessException;
import com.warranty.api_gateway.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.HttpClientErrorException;

@Controller
public class AuthController {
    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/profile")
    public String profile() { return "profile"; }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String registerForm() {
        return "register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String username, @RequestParam String password,
                           @RequestParam(required = false) String passwordConfirmation,
                           @RequestParam String fullName, @RequestParam String phone,
                           @RequestParam(required = false) String email, Model model) {
        try {
            if (!password.equals(passwordConfirmation)) {
                throw new BusinessException("Пароли не совпадают");
            }
            userService.registerCustomer(username, password, fullName, phone, email);
            return "redirect:/login?registered";
        } catch (BusinessException exception) {
            model.addAttribute("error", exception.getMessage());
        } catch (HttpClientErrorException.BadRequest exception) {
            model.addAttribute("error", WebExceptionHandler.extractError(exception.getResponseBodyAsString()));
        }
        model.addAttribute("username", username);
        model.addAttribute("fullName", fullName);
        model.addAttribute("phone", phone);
        model.addAttribute("email", email);
        return "register";
    }
}
