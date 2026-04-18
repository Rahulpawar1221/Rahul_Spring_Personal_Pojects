package com.example.new_tenant_management_system.Dto;

import lombok.Data;

@Data
public class tenant_complete_registration_dto {
    private String email;
    private String username;
    private String password;
    private String registrationToken;
}