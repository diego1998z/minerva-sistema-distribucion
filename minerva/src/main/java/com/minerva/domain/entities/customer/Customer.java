package com.minerva.domain.entities.customer;

import com.minerva.domain.entities.Entity;
import com.minerva.domain.entities.auditEvent.Attribute;
import com.minerva.domain.entities.auditEvent.StringAttribute;
import com.minerva.domain.exceptions.EntityRestoreException;
import com.minerva.domain.exceptions.InvalidDomainArgumentException;
import com.minerva.domain.valueObject.FullName;
import com.minerva.domain.valueObject.PhoneNumber;
import com.minerva.domain.services.Result;
import com.minerva.domain.valueObject.id.CustomerIdImpl;

import java.time.LocalDateTime;
import java.util.*;

public class Customer extends Entity<CustomerId> {
    private FullName fullName;
    // Puede ser null
    private PhoneNumber phoneNumber;
    // ------------
    private final LocalDateTime registrationDate;
    private String businessName;
    private String legalName;
    private String ruc;
    private String address;
    private String defaultDeliveryAddress;
    private String defaultDeliveryContact;
    private String defaultDeliveryPhone;
    private boolean active;
    private final Long version;

    public Customer(String fullName, String phoneNumber) throws InvalidDomainArgumentException {
        super(CustomerIdImpl.generate());
        this.fullName = new FullName(fullName);
        this.registrationDate = LocalDateTime.now();
        this.businessName = null;
        this.legalName = null;
        this.ruc = null;
        this.address = null;
        this.defaultDeliveryAddress = null;
        this.defaultDeliveryContact = null;
        this.defaultDeliveryPhone = null;
        this.active = true;
        this.version = null;
        if (phoneNumber != null) this.phoneNumber = new PhoneNumber(phoneNumber);
    }

    public Customer(CustomerId customerId, FullName fullName, String phoneNumber, LocalDateTime registrationDate) {
        this(customerId, fullName, phoneNumber, registrationDate, null, null, null, null, null, null, null);
    }

    public Customer(
            CustomerId customerId,
            FullName fullName,
            String phoneNumber,
            LocalDateTime registrationDate,
            String businessName,
            String legalName,
            String ruc,
            String address,
            String defaultDeliveryAddress,
            String defaultDeliveryContact,
            String defaultDeliveryPhone
    ) {
        this(customerId, fullName, phoneNumber, registrationDate, businessName, legalName, ruc, address,
                defaultDeliveryAddress, defaultDeliveryContact, defaultDeliveryPhone, true, null);
    }

    public Customer(
            CustomerId customerId,
            FullName fullName,
            String phoneNumber,
            LocalDateTime registrationDate,
            String businessName,
            String legalName,
            String ruc,
            String address,
            String defaultDeliveryAddress,
            String defaultDeliveryContact,
            String defaultDeliveryPhone,
            boolean active,
            Long version
    ) {
        super(customerId);
        this.fullName = fullName;
        this.registrationDate = registrationDate;
        this.businessName = normalizeNullable(businessName);
        this.legalName = normalizeNullable(legalName);
        this.ruc = validateNullableRuc(ruc);
        this.address = normalizeNullable(address);
        this.defaultDeliveryAddress = normalizeNullable(defaultDeliveryAddress);
        this.defaultDeliveryContact = normalizeNullable(defaultDeliveryContact);
        this.defaultDeliveryPhone = normalizeNullable(defaultDeliveryPhone);
        this.active = active;
        this.version = version;
        try {
            if (phoneNumber != null) this.phoneNumber = new PhoneNumber(phoneNumber);
        } catch (InvalidDomainArgumentException e) {
            throw new EntityRestoreException("Error al restaurar el cliente.", e);
        }
    }

    public FullName getFullName() {
        return fullName;
    }

    public Result<Void> updateFullName(String value) {
        try {
            FullName updated = new FullName(value);
            if (Objects.equals(fullName, updated)) return Result.fail("El nuevo nombre es igual al actual.");
            fullName = updated;
            return Result.success(null);
        } catch (InvalidDomainArgumentException exception) {
            return Result.fail(exception.getMessage());
        }
    }

    public Result<Void> updateProfile(
            String fullName,
            String phoneNumber,
            String businessName,
            String legalName,
            String ruc,
            String address,
            String defaultDeliveryAddress,
            String defaultDeliveryContact,
            String defaultDeliveryPhone
    ) {
        try {
            FullName updatedFullName = new FullName(fullName);
            PhoneNumber updatedPhone = normalizeNullable(phoneNumber) == null ? null : new PhoneNumber(phoneNumber);
            String updatedBusinessName = normalizeWithLimit(businessName, 150, "La razón social");
            String updatedLegalName = normalizeWithLimit(legalName, 150, "El nombre legal");
            String updatedRuc = validateNullableRucForUpdate(ruc);
            String updatedAddress = normalizeWithLimit(address, 255, "La dirección");
            String updatedDeliveryAddress = normalizeWithLimit(defaultDeliveryAddress, 255, "La dirección de entrega");
            String updatedDeliveryContact = normalizeWithLimit(defaultDeliveryContact, 150, "El contacto de entrega");
            String updatedDeliveryPhone = normalizeWithLimit(defaultDeliveryPhone, 20, "El teléfono de entrega");

            this.fullName = updatedFullName;
            this.phoneNumber = updatedPhone;
            this.businessName = updatedBusinessName;
            this.legalName = updatedLegalName;
            this.ruc = updatedRuc;
            this.address = updatedAddress;
            this.defaultDeliveryAddress = updatedDeliveryAddress;
            this.defaultDeliveryContact = updatedDeliveryContact;
            this.defaultDeliveryPhone = updatedDeliveryPhone;
            return Result.success(null);
        } catch (InvalidDomainArgumentException | IllegalArgumentException exception) {
            return Result.fail(exception.getMessage());
        }
    }

    public Optional<PhoneNumber> getPhoneNumber() {
        return Optional.ofNullable(phoneNumber);
    }

    public Result<Void> updatePhoneNumber(String newPhoneNumber) {
        try {
            PhoneNumber newPhoneNumberValue = new PhoneNumber(newPhoneNumber);

            if (Objects.equals(phoneNumber, newPhoneNumberValue))
                return Result.fail("El nuevo número de teléfono es igual al actual.");

            phoneNumber = newPhoneNumberValue;
            return Result.success(null);
        } catch (InvalidDomainArgumentException e) {
            return Result.fail(e.getMessage());
        }
    }

    public Result<Void> removePhoneNumber() {
        phoneNumber = null;
        return Result.success(null);
    }

    public LocalDateTime getRegistrationDate() {
        return registrationDate;
    }

    public boolean isActive() { return active; }

    public Long getVersion() { return version; }

    public Result<Void> deactivate() {
        if (!active) return Result.fail("El cliente ya está inactivo.");
        active = false;
        return Result.success(null);
    }

    public Result<Void> reactivate() {
        if (active) return Result.fail("El cliente ya está activo.");
        active = true;
        return Result.success(null);
    }
    public Optional<String> getBusinessName() {
        return Optional.ofNullable(businessName);
    }

    public Optional<String> getLegalName() {
        return Optional.ofNullable(legalName);
    }

    public Optional<String> getRuc() {
        return Optional.ofNullable(ruc);
    }

    public Optional<String> getAddress() {
        return Optional.ofNullable(address);
    }

    public Optional<String> getDefaultDeliveryAddress() {
        return Optional.ofNullable(defaultDeliveryAddress);
    }

    public Optional<String> getDefaultDeliveryContact() {
        return Optional.ofNullable(defaultDeliveryContact);
    }

    public Optional<String> getDefaultDeliveryPhone() {
        return Optional.ofNullable(defaultDeliveryPhone);
    }

    private static String normalizeNullable(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String normalizeWithLimit(String value, int maxLength, String label) {
        String normalized = normalizeNullable(value);
        if (normalized != null && normalized.length() > maxLength) {
            throw new IllegalArgumentException(label + " no puede superar " + maxLength + " caracteres.");
        }
        return normalized;
    }

    private static String validateNullableRucForUpdate(String value) {
        String normalized = normalizeNullable(value);
        if (normalized != null && !normalized.matches("\\d{11}")) {
            throw new IllegalArgumentException("El RUC del cliente debe tener 11 dígitos.");
        }
        return normalized;
    }

    private static String validateNullableRuc(String value) {
        String normalized = normalizeNullable(value);
        if (normalized == null) return null;
        if (!normalized.matches("\\d{11}")) {
            throw new EntityRestoreException("El RUC del cliente debe tener 11 digitos.");
        }
        return normalized;
    }


    @Override
    public Set<Attribute<?>> getAuditData() {
        Set<Attribute<?>> attributes = new HashSet<>();
        attributes.add(new StringAttribute(getId()));
        attributes.add(new StringAttribute(fullName));
        attributes.add(new StringAttribute("registrationDate", registrationDate));
        if (phoneNumber != null) attributes.add(new StringAttribute(phoneNumber));
        if (businessName != null) attributes.add(new StringAttribute("businessName", businessName));
        if (legalName != null) attributes.add(new StringAttribute("legalName", legalName));
        if (ruc != null) attributes.add(new StringAttribute("ruc", ruc));
        attributes.add(new StringAttribute("active", Boolean.toString(active)));
        return attributes;
    }
}
