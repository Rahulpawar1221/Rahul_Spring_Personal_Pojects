package com.example.new_tenant_management_system.Dto;

import com.example.new_tenant_management_system.Enums.PaymentMethod;

import lombok.Data;

@Data
public class tenant_pay_bill_dto {

    private Long billId;
    private PaymentMethod paymentMethod;
    private String reference;
}