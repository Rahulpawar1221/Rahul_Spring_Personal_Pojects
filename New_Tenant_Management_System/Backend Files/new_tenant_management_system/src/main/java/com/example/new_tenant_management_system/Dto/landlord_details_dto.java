package com.example.new_tenant_management_system.Dto;

import lombok.Data;

@Data
public class landlord_details_dto {
    private String full_name;
    private String phone_number;
    private String aadhar_number;
    private String pan_number;
    private String property_address;
    private String city;
    private String state;
    private String pincode;
    private String property_type;
}