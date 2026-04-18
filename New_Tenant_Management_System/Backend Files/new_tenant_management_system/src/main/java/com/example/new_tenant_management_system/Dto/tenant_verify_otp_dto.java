package com.example.new_tenant_management_system.Dto;

import lombok.Data;

@Data
public class tenant_verify_otp_dto {
    private String email;
    private String otp;
}