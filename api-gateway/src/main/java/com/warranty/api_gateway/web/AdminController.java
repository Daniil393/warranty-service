package com.warranty.api_gateway.web;
import com.warranty.contracts.service.NotFoundException;

import com.warranty.contracts.domain.*;
import com.warranty.api_gateway.service.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.UUID;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final UserService users;
    private final EngineerService engineers;
    private final CustomerService customers;
    public AdminController(UserService users, EngineerService engineers, CustomerService customers) {
        this.users=users;
        this.engineers=engineers;
        this.customers=customers;
    }

    @GetMapping("/users")
    public String list(Model model) {
        model.addAttribute("accounts",users.accounts());
        return "admin/users";
    }

    @GetMapping("/users/form")
    public String form(@RequestParam(required=false) UUID id, Model model) {
        UserAccount account = id==null ? new UserAccount() : users.accounts().stream()
                .filter(item -> item.getId().equals(id)).findFirst()
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        model.addAttribute("item",account);
        model.addAttribute("roles",Role.values());
        model.addAttribute("engineers",engineers.list());
        model.addAttribute("customers",customers.list(null));
        return "admin/form";
    }

    @PostMapping("/users")
    public String save(@ModelAttribute AccountChange change, RedirectAttributes redirect) {
        if (change.role()==Role.ENGINEER && change.engineerId()!=null) engineers.get(change.engineerId());
        users.saveAccount(change);
        redirect.addFlashAttribute("notice","Учётная запись сохранена");
        return "redirect:/admin/users";
    }

    @GetMapping("/roles")
    public String roles() { return "admin/roles"; }
    @GetMapping("/settings")
    public String settings() { return "admin/settings"; }
    @GetMapping("/catalogs")
    public String catalogs() { return "admin/catalogs"; }
}
