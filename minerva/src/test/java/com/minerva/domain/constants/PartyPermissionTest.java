package com.minerva.domain.constants;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PartyPermissionTest {

    @Test
    void operationalRolesCanEditTheirDomainButOnlyAdminCanChangeStatus() {
        assertTrue(Role.VENDEDOR.hasPermission(Permission.CUSTOMER_UPDATE));
        assertFalse(Role.VENDEDOR.hasPermission(Permission.CUSTOMER_CHANGE_STATUS));
        assertTrue(Role.ALMACENISTA.hasPermission(Permission.SUPPLIER_UPDATE));
        assertFalse(Role.ALMACENISTA.hasPermission(Permission.SUPPLIER_CHANGE_STATUS));
        assertTrue(Role.ADMIN.hasPermission(Permission.CUSTOMER_CHANGE_STATUS));
        assertTrue(Role.ADMIN.hasPermission(Permission.SUPPLIER_CHANGE_STATUS));
    }
}
