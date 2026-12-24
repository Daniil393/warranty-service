package com.warranty.customer_service.web;

import com.warranty.customer_service.repository.UserAccountRepository;
import com.warranty.customer_service.service.UserService;
import com.warranty.contracts.domain.UserAccount;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class AuthController {
    private final UserService userService;
    private final UserAccountRepository userRepository;

    public AuthController(UserService userService, UserAccountRepository userRepository) {
        this.userService = userService;
        this.userRepository = userRepository;
    }

    @GetMapping("/internal/accounts")
    public java.util.List<UserAccount> accounts(@org.springframework.web.bind.annotation.RequestHeader("X-User") String actor) {
        return userService.accounts(actor);
    }

    @PostMapping("/internal/accounts")
    public void saveAccount(@org.springframework.web.bind.annotation.RequestHeader("X-User") String actor,
                            @RequestBody com.warranty.contracts.domain.AccountChange change) {
        userService.saveAccount(actor,change);
    }

    @PostMapping("/auth/login")
    public UserAccount login(@RequestBody LoginRequest request) {
        return userService.authenticate(request.username(), request.password());
    }

    @PostMapping({"/auth/register", "/customers/register"})
    public UserAccount register(@RequestBody RegistrationRequest request) {
        return userService.registerCustomer(request.username(), request.password(), request.fullName(),
                request.phone(), request.email());
    }

    @GetMapping("/users/by-username/{username}")
    public UserAccount getByUsername(@PathVariable String username) {
        return userService.getByUsername(username);
    }

    @GetMapping("/internal/users/exists")
    public boolean engineerExists(@RequestParam UUID engineerId) {
        return userRepository.existsByEngineerId(engineerId);
    }

    @PostMapping("/users/engineer/link")
    public void linkEngineer(@RequestParam UUID engineerId) {
        userService.linkEngineer(engineerId);
    }

    public record LoginRequest(String username, String password) { }
    public record RegistrationRequest(String username, String password, String fullName, String phone, String email) { }
}
