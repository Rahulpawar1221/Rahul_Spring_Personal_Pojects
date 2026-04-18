package com.example.new_tenant_management_system.Entity;

import java.time.LocalDateTime;

import com.example.new_tenant_management_system.Enums.TermType;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(
	    name = "tenant_tc_responses",
	    uniqueConstraints = @UniqueConstraint(
	        columnNames = {"tenant_username", "landlord_code", "term_number"}
	    )
	)
public class tenant_tc_responses {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Version
    private Long version;

    @Column(name = "tenant_username", nullable = false)
    private String tenant_username;

    @Column(name = "landlord_code", nullable = false)
    private String landlord_code;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private tenant_entity tenant;

    // Term number for ordering — 1, 2, 3...
    @Column(name = "term_number", nullable = false)
    private Integer term_number;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "term_type", nullable = false)
    private TermType term_type;

    // The actual term text
    @Column(name = "term_text", nullable = false, columnDefinition = "TEXT")
    private String term_text;

    @Enumerated(EnumType.STRING)
    @Column(name = "term_status", nullable = false)
    private TermStatus term_status = TermStatus.PENDING;

    @Column(name = "responded_at")
    private LocalDateTime responded_at;
    
    @Column(name = "term_value")
    private Double term_value;
    
    @PrePersist
    @PreUpdate
    public void syncUsername() {
        if (this.tenant != null) {
            this.tenant_username = this.tenant.getUsername();
        }
    }
}
