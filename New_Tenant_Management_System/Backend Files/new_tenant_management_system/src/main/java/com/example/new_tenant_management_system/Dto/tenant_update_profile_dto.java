package com.example.new_tenant_management_system.Dto;

import lombok.Data;

@Data
public class tenant_update_profile_dto {
    private String full_name;
    private String phone_number;
    //private String email;
    private String aadhar_number;
    private String pan_number;
    private String permanent_address;
    private String permanent_city;
    private String permanent_state;
    private String permanent_pincode;
}