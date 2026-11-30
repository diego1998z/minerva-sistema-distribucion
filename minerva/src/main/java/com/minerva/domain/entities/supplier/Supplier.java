package com.minerva.domain.entities.supplier;

import com.minerva.domain.entities.auditEvent.Attribute;
import com.minerva.domain.entities.auditEvent.StringAttribute;
import com.minerva.domain.exceptions.EntityRestoreException;
import com.minerva.domain.exceptions.InvalidDomainArgumentException;
import com.minerva.domain.valueObject.PhoneNumber;
import com.minerva.domain.services.Result;
import com.minerva.domain.exceptions.DomainException;
import com.minerva.domain.entities.Entity;
import com.minerva.domain.valueObject.RUC;
import com.minerva.domain.valueObject.SupplierName;
import com.minerva.domain.valueObject.id.SupplierIdImpl;

import java.time.LocalDateTime;
import java.util.*;

public class Supplier extends Entity<SupplierId> {
    private SupplierName supplierName;
    // Puede ser null
    private RUC ruc;
    private PhoneNumber phoneNumber;
    // ------------
    private final LocalDateTime registrationDate;
    private boolean active;
    private final Long version;

    public Supplier(String supplierName, String ruc, String phoneNumber) throws DomainException {
        super(SupplierIdImpl.generate());
        if (ruc != null) this.ruc = new RUC(ruc);
        if (phoneNumber != null) this.phoneNumber = new PhoneNumber(phoneNumber);
        this.supplierName = new SupplierName(supplierName);
        this.registrationDate = LocalDateTime.now();
        this.active = true;
        this.version = null;
    }

    public Supplier(UUID supplierId, String supplierName, String ruc, String phoneNumber, LocalDateTime registrationDate) {
        this(supplierId, supplierName, ruc, phoneNumber, registrationDate, true, null);
    }

    public Supplier(UUID supplierId, String supplierName, String ruc, String phoneNumber,
                    LocalDateTime registrationDate, boolean active, Long version) {
        this(restoreId(supplierId), restoreName(supplierName), restoreRuc(ruc), restorePhoneNumber(phoneNumber),
                registrationDate, active, version);
    }

    private Supplier(SupplierId supplierId, SupplierName supplierName, RUC ruc,
                     PhoneNumber phoneNumber, LocalDateTime registrationDate, boolean active, Long version) {
        super(supplierId);
        this.supplierName = supplierName;
        this.ruc = ruc;
        this.phoneNumber = phoneNumber;
        this.registrationDate = registrationDate;
        this.active = active;
        this.version = version;
    }

    private static SupplierId restoreId(UUID supplierId) {
        try {
            return new SupplierIdImpl(supplierId);
        } catch (InvalidDomainArgumentException e) {
            throw new EntityRestoreException("Error al restaurar el ID del proveedor.", e);
        }
    }

    private static SupplierName restoreName(String supplierName) {
        try {
            return new SupplierName(supplierName);
        } catch (InvalidDomainArgumentException e) {
            throw new EntityRestoreException("Error al restaurar el nombre del proveedor.", e);
        }
    }

    private static RUC restoreRuc(String ruc) {
        if (ruc == null) return null;
        try {
            return new RUC(ruc);
        } catch (InvalidDomainArgumentException e) {
            throw new EntityRestoreException("Error al restaurar el RUC del proveedor.", e);
        }
    }

    private static PhoneNumber restorePhoneNumber(String phoneNumber) {
        if (phoneNumber == null) return null;
        try {
            return new PhoneNumber(phoneNumber);
        } catch (InvalidDomainArgumentException e) {
            throw new EntityRestoreException("Error al restaurar el teléfono del proveedor.", e);
        }
    }

    public Result<Void> updatePhoneNumber(String newPhoneNumber) {
        try {
            PhoneNumber newPhoneNumberValue = new PhoneNumber(newPhoneNumber);
            if (Objects.equals(phoneNumber, newPhoneNumberValue))
                return Result.fail("El nuevo número de teléfono es igual al actual.");
            this.phoneNumber = newPhoneNumberValue;
            return Result.success(null);
        } catch (InvalidDomainArgumentException e) {
            return Result.fail(e.getMessage());
        }
    }

    public Result<Void> updateSupplierName(String value) {
        try {
            SupplierName updated = new SupplierName(value);
            if (Objects.equals(supplierName, updated)) return Result.fail("El nuevo nombre es igual al actual.");
            supplierName = updated;
            return Result.success(null);
        } catch (InvalidDomainArgumentException exception) {
            return Result.fail(exception.getMessage());
        }
    }

    public Result<Void> updateProfile(String supplierName, String ruc, String phoneNumber) {
        try {
            SupplierName updatedName = new SupplierName(supplierName);
            RUC updatedRuc = normalizeNullable(ruc) == null ? null : new RUC(ruc.trim());
            PhoneNumber updatedPhone = normalizeNullable(phoneNumber) == null ? null : new PhoneNumber(phoneNumber.trim());
            this.supplierName = updatedName;
            this.ruc = updatedRuc;
            this.phoneNumber = updatedPhone;
            return Result.success(null);
        } catch (InvalidDomainArgumentException exception) {
            return Result.fail(exception.getMessage());
        }
    }

    private static String normalizeNullable(String value) {
        if (value == null) return null;
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }

    public Result<Void> updateRuc(String newRuc) {
        try {
            RUC newRucValue = new RUC(newRuc);
            if (Objects.equals(ruc, newRucValue))
                return Result.fail("El nuevo RUC es igual al actual.");
            this.ruc = newRucValue;
            return Result.success(null);
        } catch (InvalidDomainArgumentException e) {
            return Result.fail(e.getMessage());
        }
    }

    public void removePhoneNumber() {
        this.phoneNumber = null;
    }

    public SupplierName getSupplierName() {
        return supplierName;
    }

    public LocalDateTime getRegistrationDate() {
        return registrationDate;
    }

    public boolean isActive() { return active; }

    public Long getVersion() { return version; }

    public Result<Void> deactivate() {
        if (!active) return Result.fail("El proveedor ya está inactivo.");
        active = false;
        return Result.success(null);
    }

    public Result<Void> reactivate() {
        if (active) return Result.fail("El proveedor ya está activo.");
        active = true;
        return Result.success(null);
    }

    public Optional<RUC> getRuc() {
        return Optional.ofNullable(ruc);
    }

    public Optional<PhoneNumber> getPhoneNumber() {
        return Optional.ofNullable(phoneNumber);
    }

    @Override
    public Set<Attribute<?>> getAuditData() {
        Set<Attribute<?>> attributes = new HashSet<>();
        attributes.add(new StringAttribute(getId()));
        attributes.add(new StringAttribute(supplierName));
        attributes.add(new StringAttribute("registrationDate", registrationDate));
        if (ruc != null) attributes.add(new StringAttribute(ruc));
        if (phoneNumber != null) attributes.add(new StringAttribute(phoneNumber));
        attributes.add(new StringAttribute("active", Boolean.toString(active)));
        return attributes;
    }
}

