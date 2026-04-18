package com.example.new_tenant_management_system.Entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Data;

@Data
@Entity
@Table(
    name = "tenant_landlord_identity_link",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = {"aadhar_number"}),
        @UniqueConstraint(columnNames = {"pan_number"})
    }
)
public class tenant_landlord_identity_link {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 🔗 strict link with tenant
    @OneToOne
    @JoinColumn(name = "tenant_id", nullable = false, unique = true)
    private tenant_entity tenant;

    @Column(name = "username", nullable = false)
    private String username;

    @Column(name = "email", nullable = false)
    private String email;

    @Column(name = "aadhar_number", nullable = false, unique=true)
    private String aadharNumber;

    @Column(name = "pan_number", nullable = false, unique=true)
    private String panNumber;

    @Column(name = "landlord_code", nullable = false)
    private String landlord_code;

    @Column(name = "linked_at", nullable = false)
    private LocalDateTime linked_at;
}