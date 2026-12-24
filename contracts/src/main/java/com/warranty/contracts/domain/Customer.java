package com.warranty.contracts.domain;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.UUID;

public class Customer {
    public static final String PHONE_PATTERN =
            "\\+7 ?(?:[0-9]{3}|\\([0-9]{3}\\))[ \\-]?[0-9]{3}[ \\-]?[0-9]{2}[ \\-]?[0-9]{2}";
    public static final String PHONE_HINT = "Введите +7 и 10 цифр, например +7 900 123-45-67";

    private UUID id;
    @NotBlank(message = "Укажите ФИО")
    @Size(max = 255, message = "ФИО не должно превышать 255 символов")
    private String fullName;
    @NotBlank(message = "Укажите телефон")
    @Pattern(regexp = PHONE_PATTERN, message = PHONE_HINT)
    private String phone;
    @Email(message = "Некорректный email")
    @Size(max = 255, message = "Email не должен превышать 255 символов")
    private String email;
    private LocalDateTime createdAt;

    public Customer() {
    }

    public Customer(String fullName, String phone, String email) {
        this.fullName = fullName;
        this.phone = phone;
        this.email = email;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
