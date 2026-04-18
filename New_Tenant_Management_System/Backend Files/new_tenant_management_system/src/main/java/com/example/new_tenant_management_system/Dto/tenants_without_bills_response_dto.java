package com.example.new_tenant_management_system.Dto;

import java.util.List;

import com.example.new_tenant_management_system.Entity.tenant_entity;

import lombok.Data;

@Data
public class tenants_without_bills_response_dto {

    private List<tenant_entity> billingNotActivated;
    private List<tenant_entity> billNotGenerated;
}