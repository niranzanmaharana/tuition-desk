package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class TenantEntitlementsView {
    private Long tenantId;
    private List<EntitlementModuleView> modules = new ArrayList<>();
}
