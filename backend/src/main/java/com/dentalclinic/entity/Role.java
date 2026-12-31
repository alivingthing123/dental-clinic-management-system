package com.dentalclinic.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "roles")
public class Role {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "role_name", nullable = false, unique = true, length = 50)
    private String roleName;


    public static class RoleBuilder {
        private Long id;
        private String roleName;

        RoleBuilder() {
        }

        /**
         * @return {@code this}.
         */
        public Role.RoleBuilder id(Long id) {
            this.id = id;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public Role.RoleBuilder roleName(String roleName) {
            this.roleName = roleName;
            return this;
        }

        public Role build() {
            return new Role(this.id, this.roleName);
        }

        @Override
        public String toString() {
            return "Role.RoleBuilder(id=" + this.id + ", roleName=" + this.roleName + ")";
        }
    }

    public static Role.RoleBuilder builder() {
        return new Role.RoleBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getRoleName() {
        return this.roleName;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setRoleName(String roleName) {
        this.roleName = roleName;
    }

    public Role() {
    }

    public Role(Long id, String roleName) {
        this.id = id;
        this.roleName = roleName;
    }
}
