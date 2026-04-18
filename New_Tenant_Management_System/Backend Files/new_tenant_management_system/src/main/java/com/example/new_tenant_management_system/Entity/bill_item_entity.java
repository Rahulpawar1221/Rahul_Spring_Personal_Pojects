package com.example.new_tenant_management_system.Entity;

import com.example.new_tenant_management_system.Enums.BillItemType;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "bill_item")
public class bill_item_entity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "bill_id")
    private bill_entity bill;

    @Enumerated(EnumType.STRING)
    @Column(name = "type")
    private BillItemType type;

    @Column(name = "description")
    private String description;

    @Column(name = "quantity")
    private Double quantity;

    @Column(name = "unit_price")
    private Double unitPrice;

    @Column(name = "amount")
    private Double amount;
    
    @Column(name = "units_consumed")
    private Double unitsConsumed;
}
