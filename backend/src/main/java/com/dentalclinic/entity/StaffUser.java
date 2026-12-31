package com.dentalclinic.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.LocalDateTime;

@Entity
@Table(name = "staff_users")
public class StaffUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;
    @Column(nullable = false, unique = true, length = 50)
    private String username;
    @JsonIgnore
    @Column(nullable = false)
    private String password;
    @Column(nullable = false, length = 100)
    private String name;
    @Column(length = 100)
    private String email;
    @Column(name = "phone_number", length = 20)
    private String phoneNumber;
    @Column(name = "is_active")
    private Boolean isActive;
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    private static Boolean $default$isActive() {
        return true;
    }


    public static class StaffUserBuilder {
        private Long id;
        private Role role;
        private String username;
        private String password;
        private String name;
        private String email;
        private String phoneNumber;
        private boolean isActive$set;
        private Boolean isActive$value;
        private LocalDateTime createdAt;

        StaffUserBuilder() {
        }

        /**
         * @return {@code this}.
         */
        public StaffUser.StaffUserBuilder id(Long id) {
            this.id = id;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public StaffUser.StaffUserBuilder role(Role role) {
            this.role = role;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public StaffUser.StaffUserBuilder username(String username) {
            this.username = username;
            return this;
        }

        /**
         * @return {@code this}.
         */
        @JsonIgnore
        public StaffUser.StaffUserBuilder password(String password) {
            this.password = password;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public StaffUser.StaffUserBuilder name(String name) {
            this.name = name;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public StaffUser.StaffUserBuilder email(String email) {
            this.email = email;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public StaffUser.StaffUserBuilder phoneNumber(String phoneNumber) {
            this.phoneNumber = phoneNumber;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public StaffUser.StaffUserBuilder isActive(Boolean isActive) {
            this.isActive$value = isActive;
            isActive$set = true;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public StaffUser.StaffUserBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public StaffUser build() {
            Boolean isActive$value = this.isActive$value;
            if (!this.isActive$set) isActive$value = StaffUser.$default$isActive();
            return new StaffUser(this.id, this.role, this.username, this.password, this.name, this.email, this.phoneNumber, isActive$value, this.createdAt);
        }

        @Override
        public String toString() {
            return "StaffUser.StaffUserBuilder(id=" + this.id + ", role=" + this.role + ", username=" + this.username + ", password=" + this.password + ", name=" + this.name + ", email=" + this.email + ", phoneNumber=" + this.phoneNumber + ", isActive$value=" + this.isActive$value + ", createdAt=" + this.createdAt + ")";
        }
    }

    public static StaffUser.StaffUserBuilder builder() {
        return new StaffUser.StaffUserBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public Role getRole() {
        return this.role;
    }

    public String getUsername() {
        return this.username;
    }

    public String getPassword() {
        return this.password;
    }

    public String getName() {
        return this.name;
    }

    public String getEmail() {
        return this.email;
    }

    public String getPhoneNumber() {
        return this.phoneNumber;
    }

    public Boolean getIsActive() {
        return this.isActive;
    }

    public LocalDateTime getCreatedAt() {
        return this.createdAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public StaffUser() {
        this.isActive = StaffUser.$default$isActive();
    }

    public StaffUser(Long id, Role role, String username, String password, String name, String email, String phoneNumber, Boolean isActive, LocalDateTime createdAt) {
        this.id = id;
        this.role = role;
        this.username = username;
        this.password = password;
        this.name = name;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.isActive = isActive;
        this.createdAt = createdAt;
    }
}
