package com.example.new_tenant_management_system.Entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

@Data
@Entity
@Table(name = "super_admin")
public class super_admin_entity {

	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
 
    @Column(name = "username", nullable = false, unique = true)
    private String username;
 
    @Column(name = "email", nullable = false, unique = true)
    private String email;
 
    @Column(name = "password", nullable = false)
    private String password;
 
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private Roles role;
 
    @Column(name = "is_active", nullable = false)
    private boolean active = true;
 
    @Column(name = "last_login")
    private LocalDateTime last_login;
 
    @Column(name = "created_at", nullable = false)
    private LocalDateTime created_at;
    
    @Column(name = "created_by", nullable = false)
    private String created_by;
}
