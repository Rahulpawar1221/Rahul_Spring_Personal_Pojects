package com.example.new_tenant_management_system.Dto;

import java.util.List;
import lombok.Data;

@Data
public class tenant_tc_submit_response_dto {
    private List<tenant_tc_response_item_dto> responses;
}