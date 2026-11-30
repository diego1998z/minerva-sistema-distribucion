package com.minerva.domain.entities;

import com.minerva.domain.entities.customer.Customer;
import com.minerva.domain.entities.supplier.Supplier;
import com.minerva.domain.valueObject.FullName;
import com.minerva.domain.valueObject.id.CustomerIdImpl;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNull;

class AssignedIdentifierVersionTest {

    @Test
    void assignedIdentifiersStillUseNullVersionForNewCustomersAndSuppliers() throws Exception {
        Customer customer = new Customer(CustomerIdImpl.generate(), new FullName("Cliente Nuevo"),
                "987654321", LocalDateTime.now(), "Empresa Nueva", "Empresa Nueva SAC",
                "20600000999", "Av. Nueva 1", "Av. Entrega 1", "Contacto", "977777777");
        Supplier supplier = new Supplier(UUID.randomUUID(), "Proveedor Nuevo", "20600000888",
                "966666666", LocalDateTime.now());

        assertNull(customer.getVersion(), "Spring Data needs a null @Version to persist an assigned UUID as new");
        assertNull(supplier.getVersion(), "assigned supplier UUIDs must preserve new-entity detection");
    }
}
