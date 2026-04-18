package com.example.new_tenant_management_system.Dto;

import java.util.List;

import lombok.Data;

@Data
public class landlord_send_proposal_dto {

    private List<proposal_item_dto> items;
}
