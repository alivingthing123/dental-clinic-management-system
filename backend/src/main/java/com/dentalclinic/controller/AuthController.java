package com.dentalclinic.controller;

import com.dentalclinic.config.SecurityConfig;
import com.dentalclinic.dto.AccountDTO.*;
import com.dentalclinic.entity.StaffUser;
import com.dentalclinic.repository.StaffUserRepository;
import com.dentalclinic.service.AccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AccountService accounts;
    private final StaffUserRepository users;

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("token", token.getToken());
    }

    @GetMapping("/status")
    public Map<String, Boolean> status() {
        return Map.of("setupRequired", !users.existsByRole_RoleNameIgnoreCase("ADMIN"));
    }

    @PostMapping("/setup")
    @ResponseStatus(HttpStatus.CREATED)
    public StaffUser setup(@Valid @RequestBody Register dto, HttpServletRequest request) {
        var user = accounts.setup(dto);
        signIn(request, user);
        return user;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> register(@Valid @RequestBody Register dto) {
        accounts.register(dto);
        return Map.of("message", "Account requested. An administrator must activate it before you can sign in.");
    }

    @PostMapping("/login")
    public StaffUser login(@Valid @RequestBody Login dto, HttpServletRequest request) {
        var user = accounts.login(dto);
        signIn(request, user);
        return user;
    }

    private void signIn(HttpServletRequest request, StaffUser user) {
        request.getSession();
        request.changeSessionId();
        request.getSession().setAttribute(SecurityConfig.USER_ID, user.getId());
    }

    @GetMapping("/me")
    public StaffUser me(Principal principal) {
        return accounts.get(principal.getName());
    }

    @PutMapping("/me")
    public StaffUser profile(Principal principal, @Valid @RequestBody Profile dto) {
        return accounts.profile(principal.getName(), dto);
    }

    @PutMapping("/password")
    public Map<String, String> password(Principal principal, @Valid @RequestBody Password dto, HttpServletRequest request) {
        accounts.password(principal.getName(), dto);
        request.getSession().invalidate();
        return Map.of("message", "Password updated. Please sign in again.");
    }

    @PostMapping("/logout")
    public Map<String, String> logout(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session != null) session.invalidate();
        return Map.of("message", "Signed out.");
    }

    public AuthController(AccountService accounts, StaffUserRepository users) {
        this.accounts = accounts;
        this.users = users;
    }
}
