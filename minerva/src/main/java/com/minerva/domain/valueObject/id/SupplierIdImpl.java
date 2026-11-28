package com.minerva.domain.valueObject.id;

import com.minerva.domain.entities.auditEvent.Attribute;
import com.minerva.domain.entities.auditEvent.StringAttribute;
import com.minerva.domain.entities.supplier.SupplierId;
import com.minerva.domain.exceptions.NullValueException;
import com.minerva.domain.exceptions.InvalidDomainArgumentException;
import com.minerva.domain.exceptions.UnexpectedDomainException;
import com.minerva.domain.valueObject.ValueObject;

import java.util.Set;
import java.util.UUID;

public final class SupplierIdImpl extends ValueObject<UUID> implements SupplierId {

    public SupplierIdImpl(UUID value) throws NullValueException {
        super(value);
    }

    public static SupplierIdImpl generate() {
        try {
            return new SupplierIdImpl(UUID.randomUUID());
        } catch (NullValueException e) {
            throw new UnexpectedDomainException(
                    "Error al generar el ID de supplier: " + e.getMessage(),
                    e
            );
        }
    }

    public static SupplierIdImpl fromString(String value) throws InvalidDomainArgumentException {
        if (value == null || value.isBlank()) {
            throw new InvalidDomainArgumentException("El ID del proveedor no puede estar vacío.");
        }

        try {
            return new SupplierIdImpl(UUID.fromString(value));
        } catch (IllegalArgumentException e) {
            throw new InvalidDomainArgumentException("El ID del proveedor no tiene un formato UUID válido.", e);
        }
    }

    @Override
    public UUID getIdValue() {
        return getValue();
    }

    @Override
    public String getIdValueAsString() {
        return getValue().toString();
    }

    @Override
    public String getIdName() {
        return "supplierId";
    }

    @Override
    public String getAuditSubjectName() {
        return "supplierId";
    }

    @Override
    public Id<?> getAuditSubjectId() {
        return this;
    }

    @Override
    public Set<Attribute<?>> getAuditData() {
        return Set.of(
                new StringAttribute(getAuditSubjectId())
        );
    }
}
