package com.minerva.domain.entities.sale;

import com.minerva.domain.entities.auditEvent.Attribute;
import com.minerva.domain.constants.UnitOfMeasure;
import com.minerva.domain.entities.auditEvent.NumericAttribute;
import com.minerva.domain.entities.auditEvent.StringAttribute;
import com.minerva.domain.exceptions.DomainException;
import com.minerva.domain.entities.Entity;
import com.minerva.domain.valueObject.ProductQuantity;
import com.minerva.domain.valueObject.Money;
import com.minerva.domain.valueObject.id.SaleDetailIdImpl;

import java.util.Set;

class SaleDetail extends Entity<SaleDetailId> {
    private final ProductQuantity quantity;
    private final Money unitPrice;
    private final UnitOfMeasure unitOfMeasure;
    private final String presentationLabel;

    public SaleDetail(ProductQuantity quantity, Money unitPrice) throws DomainException {
        this(quantity, unitPrice, UnitOfMeasure.UNIDAD, null);
    }

    public SaleDetail(ProductQuantity quantity, Money unitPrice, UnitOfMeasure unitOfMeasure,
                      String presentationLabel) throws DomainException {
        super(SaleDetailIdImpl.generate());

        if (quantity == null) throw new DomainException("La CANTIDAD DE PRODUCTO no puede estar vacía.");
        if (quantity.isZeroOrLess()) throw new DomainException("La CANTIDAD DE PRODUCTO debe ser mayor a 0.");
        if (unitPrice == null) throw new DomainException("El PRECIO UNITARIO no puede estar vacío.");
        if (unitPrice.isZeroOrLess()) throw new DomainException("El PRECIO UNITARIO debe ser mayor a 0.");
        if (unitOfMeasure == null) throw new DomainException("La UNIDAD DE MEDIDA no puede estar vacía.");

        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.unitOfMeasure = unitOfMeasure;
        this.presentationLabel = normalize(presentationLabel);
    }

    public SaleDetail(SaleDetailId saleDetailId, ProductQuantity quantity, Money unitPrice) {
        this(saleDetailId, quantity, unitPrice, UnitOfMeasure.UNIDAD, null);
    }

    public SaleDetail(SaleDetailId saleDetailId, ProductQuantity quantity, Money unitPrice,
                      UnitOfMeasure unitOfMeasure, String presentationLabel) {
        super(saleDetailId);
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.unitOfMeasure = unitOfMeasure;
        this.presentationLabel = normalize(presentationLabel);
    }

    private static String normalize(String value) {
        if (value == null) return null;
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }

    public Money calculateSubTotal() {
        return unitPrice.multiply(quantity.getValue());
    }

    public ProductQuantity getQuantity() {
        return quantity;
    }

    public Money getUnitPrice() {
        return unitPrice;
    }

    public UnitOfMeasure getUnitOfMeasure() { return unitOfMeasure; }

    public String getPresentationLabel() { return presentationLabel; }

    @Override
    public Set<Attribute<?>> getAuditData() {
        Set<Attribute<?>> attributes = new java.util.HashSet<>();
        attributes.add(new StringAttribute(getId()));
        attributes.add(new NumericAttribute("quantity", quantity));
        attributes.add(new NumericAttribute("unitPrice", unitPrice));
        attributes.add(new StringAttribute("unitOfMeasure", unitOfMeasure.name()));
        if (presentationLabel != null) attributes.add(new StringAttribute("presentationLabel", presentationLabel));
        return Set.copyOf(attributes);
    }
}
