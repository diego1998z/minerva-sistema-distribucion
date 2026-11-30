package com.minerva.infrastructure.persistence.repository;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class UnitPresentationMigrationStaticTest {

    @Test
    void v14AddsUnitsSnapshotsAndReversiblePartyStateWithoutConversions() throws Exception {
        String sql = Files.readString(Path.of(
                "src/main/resources/db/migration/V14__add_units_and_party_lifecycle.sql"));

        assertThat(sql)
                .contains("CREATE TYPE unit_of_measure")
                .contains("ADD COLUMN unit_of_measure unit_of_measure")
                .contains("ALTER TABLE order_detail")
                .contains("ALTER TABLE sale_detail")
                .contains("ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE")
                .contains("ADD COLUMN version BIGINT NOT NULL DEFAULT 0")
                .contains("CUSTOMER_UPDATE")
                .contains("CUSTOMER_CHANGE_STATUS")
                .contains("SUPPLIER_UPDATE")
                .contains("SUPPLIER_CHANGE_STATUS")
                .contains("WHERE sku = 'AGUA-0004-DEMO'")
                .doesNotContain("UPDATE product SET stock = stock *");
    }
}
