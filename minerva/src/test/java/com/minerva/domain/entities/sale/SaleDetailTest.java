package com.minerva.domain.entities.sale;

import com.minerva.domain.constants.UnitOfMeasure;
import com.minerva.domain.exceptions.DomainException;
import com.minerva.domain.valueObject.Money;
import com.minerva.domain.valueObject.ProductQuantity;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SaleDetailTest {

    @Test
    void preservesCommercialUnitAndPresentationSnapshot() throws DomainException {
        SaleDetail detail = new SaleDetail(new ProductQuantity(BigDecimal.ONE),
                new Money(new BigDecimal("12.00")), UnitOfMeasure.CAJA, "12 botellas");

        assertEquals(UnitOfMeasure.CAJA, detail.getUnitOfMeasure());
        assertEquals("12 botellas", detail.getPresentationLabel());
    }

    @Test
    void calculateSubTotalNormalizesToMoneyScaleUsingHalfUp() throws DomainException {
        SaleDetail detail = new SaleDetail(
                new ProductQuantity(new BigDecimal("1.005")),
                new Money(new BigDecimal("1.00"))
        );

        Money subtotal = detail.calculateSubTotal();

        assertEquals(new BigDecimal("1.01"), subtotal.getValue());
        assertEquals(Money.MAX_DECIMALS, subtotal.getValue().scale());
    }
}
