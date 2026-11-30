package com.minerva.integration;

import com.minerva.integration.support.IntegrationFixtures;
import com.minerva.integration.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PartyLifecycleIntegrationTest extends IntegrationTest {

    @Test
    void adminEditsAndDeactivatesCustomerWithVersionWhileSellerCannotChangeState() throws Exception {
        IntegrationFixtures.CustomerFixture customer = fixtures.customer();
        String adminJwt = api.login(fixtures.admin());
        String sellerJwt = api.login(fixtures.seller());

        api.patch("/api/v1/customers/" + customer.id(), adminJwt, Map.ofEntries(
                        Map.entry("fullName", "Cliente Mayorista Editado"),
                        Map.entry("phoneNumber", "911111113"),
                        Map.entry("businessName", "Mayorista Minerva"),
                        Map.entry("legalName", "Mayorista Minerva SAC"),
                        Map.entry("ruc", "20600000003"),
                        Map.entry("address", "Av. Editada 100"),
                        Map.entry("defaultDeliveryAddress", "Av. Entrega 300"),
                        Map.entry("defaultDeliveryContact", "Contacto Editado"),
                        Map.entry("defaultDeliveryPhone", "933333333"),
                        Map.entry("version", 0)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.businessName").value("Mayorista Minerva"))
                .andExpect(jsonPath("$.version").value(1));

        api.patch("/api/v1/customers/" + customer.id(), adminJwt, Map.of(
                        "fullName", "Cambio obsoleto", "version", 0))
                .andExpect(status().isConflict());

        api.delete("/api/v1/customers/" + customer.id() + "?version=1", sellerJwt)
                .andExpect(status().isForbidden());
        api.delete("/api/v1/customers/" + customer.id() + "?version=1", adminJwt)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        api.get("/api/v1/customers", sellerJwt)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.customerId == '%s')]".formatted(customer.id())).isEmpty());
        api.post("/api/v1/customers/" + customer.id() + "/reactivate", adminJwt, Map.of("version", 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.version").value(3));
    }

    @Test
    void inactiveCustomerCannotBeUsedInNewSaleButHistoricalLookupRemainsAvailable() throws Exception {
        IntegrationFixtures.CustomerFixture customer = fixtures.customer();
        IntegrationFixtures.ProductFixture product = fixtures.product(new BigDecimal("10.000"));
        String adminJwt = api.login(fixtures.admin());
        String sellerJwt = api.login(fixtures.seller());

        api.post("/api/v1/sales", sellerJwt, Map.of(
                        "customerId", customer.id().toString(),
                        "payments", List.of(),
                        "items", List.of(Map.of("productId", product.id().toString(), "quantity", 1))))
                .andExpect(status().isCreated());
        UUID historicalSaleId = jdbcTemplate.queryForObject("SELECT sale_id FROM sale", UUID.class);

        api.delete("/api/v1/customers/" + customer.id() + "?version=0", adminJwt)
                .andExpect(status().isOk());

        api.post("/api/v1/sales", sellerJwt, Map.of(
                        "customerId", customer.id().toString(),
                        "payments", List.of(),
                        "items", List.of(Map.of("productId", product.id().toString(), "quantity", 1))))
                .andExpect(status().isConflict());

        api.get("/api/v1/customers/" + customer.id(), sellerJwt)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
        api.get("/api/v1/sales/" + historicalSaleId, sellerJwt)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(customer.id().toString()))
                .andExpect(jsonPath("$.customerName").value("Minerva Test"));
    }

    @Test
    void warehouseEditsSupplierWhileOnlyAdminChangesItsReversibleStatus() throws Exception {
        IntegrationFixtures.SupplierFixture supplier = fixtures.supplier();
        String adminJwt = api.login(fixtures.admin());
        String warehouseJwt = api.login(fixtures.warehouseUser());

        api.patch("/api/v1/suppliers/" + supplier.id(), warehouseJwt, Map.of(
                        "supplierName", "Proveedor Mayorista Editado",
                        "ruc", "20600000012",
                        "phoneNumber", "955555555",
                        "version", 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.supplierName").value("Proveedor Mayorista Editado"))
                .andExpect(jsonPath("$.version").value(1));

        api.patch("/api/v1/suppliers/" + supplier.id(), adminJwt, Map.of(
                        "supplierName", "Cambio obsoleto", "version", 0))
                .andExpect(status().isConflict());
        api.delete("/api/v1/suppliers/" + supplier.id() + "?version=1", warehouseJwt)
                .andExpect(status().isForbidden());
        api.delete("/api/v1/suppliers/" + supplier.id() + "?version=1", adminJwt)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.version").value(2));

        api.get("/api/v1/suppliers", warehouseJwt)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.supplierId == '%s')]".formatted(supplier.id())).isEmpty());
        api.get("/api/v1/suppliers/" + supplier.id(), warehouseJwt)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        api.post("/api/v1/suppliers/" + supplier.id() + "/reactivate", adminJwt, Map.of("version", 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.version").value(3));
    }

    @Test
    void inactiveSupplierCannotBackANewProductButRemainsHistoricallyReadable() throws Exception {
        IntegrationFixtures.SupplierFixture supplier = fixtures.supplier();
        String adminJwt = api.login(fixtures.admin());
        String warehouseJwt = api.login(fixtures.warehouseUser());

        api.post("/api/v1/products", warehouseJwt,
                        productRequest(supplier, "HIST-0001-TEST", "Producto histórico", "7792000000001"))
                .andExpect(status().isCreated());
        UUID historicalProductId = jdbcTemplate.queryForObject(
                "SELECT product_id FROM product WHERE sku = 'HIST-0001-TEST'", UUID.class);

        api.delete("/api/v1/suppliers/" + supplier.id() + "?version=0", adminJwt)
                .andExpect(status().isOk());

        api.post("/api/v1/products", warehouseJwt,
                        productRequest(supplier, "INAC-0002-TEST", "Producto proveedor inactivo", "7792000000002"))
                .andExpect(status().isConflict());

        api.get("/api/v1/suppliers/" + supplier.id(), warehouseJwt)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.supplierName").value("Proveedor Integración"))
                .andExpect(jsonPath("$.active").value(false));
        api.get("/api/v1/products/" + historicalProductId, warehouseJwt)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("HIST-0001-TEST"));
    }

    private Map<String, Object> productRequest(IntegrationFixtures.SupplierFixture supplier, String sku,
                                               String name, String barcode) {
        return Map.ofEntries(
                Map.entry("sku", sku),
                Map.entry("productName", name),
                Map.entry("gainStrategy", "PORCENTAJE"),
                Map.entry("gainAmount", new BigDecimal("20")),
                Map.entry("reorderLevel", new BigDecimal("2")),
                Map.entry("barCode", barcode),
                Map.entry("saleType", "UNIDAD"),
                Map.entry("unitOfMeasure", "CAJA"),
                Map.entry("presentationLabel", "Caja x12"),
                Map.entry("productCategory", "OTROS"),
                Map.entry("purchasedFromSupplierId", supplier.id().toString()),
                Map.entry("purchaseUnitPrice", new BigDecimal("10")),
                Map.entry("purchaseQuantity", new BigDecimal("5")),
                Map.entry("purchaseExpirationDate", LocalDate.now().plusYears(1).atTime(10, 30).toString()));
    }
}
