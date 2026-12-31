package com.dentalclinic.controller;

import com.dentalclinic.dto.AccountDTO.*;
import com.dentalclinic.entity.StaffUser;
import com.dentalclinic.repository.StaffUserRepository;
import com.dentalclinic.service.AccountService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/staff")
public class StaffController {
    private final StaffUserRepository users;
    private final AccountService accounts;

    @GetMapping
    public List<StaffUser> list() {
        return users.findAll();
    }

    @GetMapping("/doctors")
    public List<StaffUser> doctors() {
        return users.findByRole_RoleNameIgnoreCaseAndIsActiveTrue("DOCTOR");
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StaffUser create(@Valid @RequestBody CreateStaff dto) {
        return accounts.create(dto.account(), dto.role(), true);
    }

    @PutMapping("/{id}")
    public StaffUser update(@PathVariable Long id, @Valid @RequestBody UpdateStaff dto, Principal principal) {
        return accounts.update(id, dto, principal.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Principal principal) {
        accounts.delete(id, principal.getName());
    }

    public StaffController(StaffUserRepository users, AccountService accounts) {
        this.users = users;
        this.accounts = accounts;
    }
}
