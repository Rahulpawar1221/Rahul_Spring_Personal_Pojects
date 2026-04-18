package com.example.new_tenant_management_system.Dto;

import java.util.List;
import lombok.Data;

@Data
public class landlord_resend_tc_dto {

    // 🔥 corrected existing rejected terms
    private List<landlord_resend_tc_item_dto> corrected_terms;

    // 🔥 optional new terms (can be both TNC or billing)
    private List<landlord_resend_tc_item_dto> new_terms;
}