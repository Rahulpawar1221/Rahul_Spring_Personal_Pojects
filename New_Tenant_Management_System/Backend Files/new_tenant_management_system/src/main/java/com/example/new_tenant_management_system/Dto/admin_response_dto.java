package com.example.new_tenant_management_system.Dto;


import java.time.LocalDateTime;
import com.example.new_tenant_management_system.Entity.Roles;
import com.example.new_tenant_management_system.Entity.admin_entity;
import lombok.Data;

@Data
public class admin_response_dto {

    private Long id;
    private String username;
    private String email;
    private Roles role;
    private boolean active;
    private LocalDateTime last_login;
    private LocalDateTime created_at;
    private String created_by;

    public admin_response_dto(admin_entity admin) {
        this.id = admin.getId();
        this.username = admin.getUsername();
        this.email = admin.getEmail();
        this.role = admin.getRole();
        this.active = admin.isActive();
        this.last_login = admin.getLast_login();
        this.created_at = admin.getCreated_at();
        this.created_by = admin.getCreated_by();
    }
}