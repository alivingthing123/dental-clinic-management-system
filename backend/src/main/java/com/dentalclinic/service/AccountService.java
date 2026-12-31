package com.dentalclinic.service;

import com.dentalclinic.dto.AccountDTO.*;
import com.dentalclinic.entity.StaffUser;
import com.dentalclinic.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountService {
    private final StaffUserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwords;
    private final AppointmentRepository appointments;

    @Transactional
    public StaffUser setup(Register dto) {
        roles.lockAdminRole().orElseThrow();
        if (users.existsByRole_RoleNameIgnoreCase("ADMIN")) throw new ResponseStatusException(HttpStatus.CONFLICT, "Initial setup is already complete. Ask an administrator for access.");
        return create(dto, "ADMIN", true);
    }

    @Transactional
    public StaffUser register(Register dto) {
        roles.lockAdminRole().orElseThrow();
        if (users.count() == 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "Create the initial administrator first.");
        return create(dto, "RECEPTIONIST", false);
    }

    @Transactional
    public StaffUser create(Register dto, String role, boolean active) {
        String username = dto.username().trim().toLowerCase(java.util.Locale.ROOT);
        if (users.existsByUsername(username)) throw new ResponseStatusException(HttpStatus.CONFLICT, "That username is already in use.");
        var resolvedRole = roles.findByRoleName(role).orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose ADMIN, DOCTOR or RECEPTIONIST."));
        return users.save(StaffUser.builder().username(username).password(passwords.encode(dto.password())).name(dto.name().trim()).email(dto.email()).phoneNumber(dto.phoneNumber()).role(resolvedRole).isActive(active).build());
    }

    public StaffUser login(Login dto) {
        var user = users.findByUsername(dto.username().trim().toLowerCase(java.util.Locale.ROOT)).orElse(null);
        if (user == null || !passwords.matches(dto.password(), user.getPassword())) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Incorrect username or password.");
        if (!Boolean.TRUE.equals(user.getIsActive())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account is inactive. Ask an administrator to activate it.");
        return user;
    }

    public StaffUser get(String username) {
        return users.findByUsername(username).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in again."));
    }

    @Transactional
    public StaffUser update(Long id, UpdateStaff dto, String actor) {
        roles.lockAdminRole().orElseThrow();
        var user = users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff member not found."));
        var role = roles.findByRoleName(dto.role()).orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid role."));
        if (dto.newPassword() != null && user.getUsername().equals(actor)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Change your own password from My profile.");
        }
        if (user.getUsername().equals(actor) && (!dto.isActive() || !"ADMIN".equals(dto.role()))) throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot deactivate or remove your own administrator access.");
        if ("ADMIN".equals(user.getRole().getRoleName()) && Boolean.TRUE.equals(user.getIsActive()) && (!dto.isActive() || !"ADMIN".equals(dto.role())) && users.countByRole_RoleNameAndIsActiveTrue("ADMIN") <= 1) throw new ResponseStatusException(HttpStatus.CONFLICT, "Keep at least one active administrator.");
        if (dto.username() != null) {
            String username = dto.username().toLowerCase(java.util.Locale.ROOT);
            if (!username.equals(user.getUsername()) && users.existsByUsername(username)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "That username is already in use.");
            }
            user.setUsername(username);
        }
        user.setName(dto.name().trim());
        user.setEmail(dto.email());
        user.setPhoneNumber(dto.phoneNumber());
        user.setRole(role);
        user.setIsActive(dto.isActive());
        if (dto.newPassword() != null) {
            user.setPassword(passwords.encode(dto.newPassword()));
        }
        return users.save(user);
    }

    @Transactional
    public StaffUser profile(String username, Profile dto) {
        var user = get(username);
        user.setName(dto.name().trim());
        user.setEmail(dto.email());
        user.setPhoneNumber(dto.phoneNumber());
        return users.save(user);
    }

    @Transactional
    public void password(String username, Password dto) {
        var user = get(username);
        if (!passwords.matches(dto.currentPassword(), user.getPassword())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect.");
        user.setPassword(passwords.encode(dto.newPassword()));
        users.save(user);
    }

    @Transactional
    public void delete(Long id, String actor) {
        roles.lockAdminRole().orElseThrow();
        var user = users.findLockedById(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff member not found."));
        if (user.getUsername().equals(actor)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot delete your own account.");
        }
        if ("ADMIN".equals(user.getRole().getRoleName()) && Boolean.TRUE.equals(user.getIsActive())
                && users.countByRole_RoleNameAndIsActiveTrue("ADMIN") <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Keep at least one active administrator.");
        }
        if (appointments.existsByDoctor_Id(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Accounts with appointment history cannot be deleted. Deactivate the account instead.");
        }
        users.delete(user);
    }

    public AccountService(StaffUserRepository users, RoleRepository roles, PasswordEncoder passwords,
            AppointmentRepository appointments) {
        this.users = users;
        this.roles = roles;
        this.passwords = passwords;
        this.appointments = appointments;
    }
}
