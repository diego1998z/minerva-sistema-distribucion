package com.minerva.domain.entities.order;

import com.minerva.domain.entities.Entity;
import com.minerva.domain.constants.UnitOfMeasure;
import com.minerva.domain.entities.auditEvent.Attribute;
import com.minerva.domain.entities.auditEvent.NumericAttribute;
import com.minerva.domain.entities.auditEvent.StringAttribute;
import com.minerva.domain.entities.product.ProductId;
import com.minerva.domain.exceptions.DomainException;
import com.minerva.domain.valueObject.Money;
import com.minerva.domain.valueObject.ProductQuantity;
import com.minerva.domain.valueObject.id.OrderDetailIdImpl;

import java.util.Set;

public class OrderDetail extends Entity<OrderDetailId> {
    private final ProductId productId;
    private final ProductQuantity quantity;
    private final Money unitPrice;
    private final UnitOfMeasure unitOfMeasure;
    private final String presentationLabel;

    public OrderDetail(ProductId productId, ProductQuantity quantity, Money unitPrice) throws DomainException {
        this(productId, quantity, unitPrice, UnitOfMeasure.UNIDAD, null);
    }

    public OrderDetail(ProductId productId, ProductQuantity quantity, Money unitPrice,
                       UnitOfMeasure unitOfMeasure, String presentationLabel) throws DomainException {
        super(OrderDetailIdImpl.generate());
        validate(productId, quantity, unitPrice, unitOfMeasure);
        this.productId = productId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.unitOfMeasure = unitOfMeasure;
        this.presentationLabel = normalizePresentation(presentationLabel);
    }

    public OrderDetail(OrderDetailId orderDetailId, ProductId productId, ProductQuantity quantity, Money unitPrice) {
        this(orderDetailId, productId, quantity, unitPrice, UnitOfMeasure.UNIDAD, null);
    }

    public OrderDetail(OrderDetailId orderDetailId, ProductId productId, ProductQuantity quantity, Money unitPrice,
                       UnitOfMeasure unitOfMeasure, String presentationLabel) {
        super(orderDetailId);
        this.productId = productId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.unitOfMeasure = unitOfMeasure;
        this.presentationLabel = normalizeRestoredPresentation(presentationLabel);
    }

    private static void validate(ProductId productId, ProductQuantity quantity, Money unitPrice,
                                 UnitOfMeasure unitOfMeasure) throws DomainException {
        if (productId == null) throw new DomainException("El producto del pedido no puede estar vacío.");
        if (quantity == null) throw new DomainException("La cantidad del pedido no puede estar vacía.");
        if (quantity.isZeroOrLess()) throw new DomainException("La cantidad del pedido debe ser mayor a 0.");
        if (unitPrice == null) throw new DomainException("El precio unitario del pedido no puede estar vacío.");
        if (unitPrice.isZeroOrLess()) throw new DomainException("El precio unitario del pedido debe ser mayor a 0.");
        if (unitOfMeasure == null) throw new DomainException("La unidad del pedido no puede estar vacía.");
    }

    private static String normalizePresentation(String value) throws DomainException {
        String normalized = normalizeRestoredPresentation(value);
        if (normalized != null && normalized.length() > 100) {
            throw new DomainException("La presentación del pedido no puede superar 100 caracteres.");
        }
        return normalized;
    }

    private static String normalizeRestoredPresentation(String value) {
        if (value == null) return null;
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }

    public ProductId getProductId() {
        return productId;
    }

    public ProductQuantity getQuantity() {
        return quantity;
    }

    public Money getUnitPrice() {
        return unitPrice;
    }

    public UnitOfMeasure getUnitOfMeasure() { return unitOfMeasure; }

    public String getPresentationLabel() { return presentationLabel; }

    public Money calculateSubTotal() {
        return unitPrice.multiply(quantity.getValue());
    }

    @Override
    public Set<Attribute<?>> getAuditData() {
        Set<Attribute<?>> attributes = new java.util.HashSet<>();
        attributes.add(new StringAttribute(getId()));
        attributes.add(new StringAttribute(productId));
        attributes.add(new NumericAttribute("quantity", quantity));
        attributes.add(new NumericAttribute("unitPrice", unitPrice));
        attributes.add(new StringAttribute("unitOfMeasure", unitOfMeasure.name()));
        if (presentationLabel != null) attributes.add(new StringAttribute("presentationLabel", presentationLabel));
        return Set.copyOf(attributes);
    }
}
