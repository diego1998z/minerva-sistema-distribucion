package com.minerva.application.service;

import com.minerva.application.exceptions.ConflictException;
import com.minerva.application.exceptions.ResourceNotFoundException;
import com.minerva.application.exceptions.UnauthorizedActionException;
import com.minerva.application.port.driven.CurrentUserProvider;
import com.minerva.application.port.drivers.SupplierUseCase;
import com.minerva.domain.constants.Permission;
import com.minerva.domain.constants.Role;
import com.minerva.domain.entities.auditEvent.CollectionAuditTarget;
import com.minerva.domain.entities.supplier.Supplier;
import com.minerva.domain.entities.supplier.SupplierId;
import com.minerva.domain.exceptions.DomainException;
import com.minerva.domain.repositories.SupplierRepository;
import com.minerva.domain.repositories.UserRepository;
import com.minerva.domain.services.Result;
import com.minerva.domain.valueObject.PhoneNumber;
import com.minerva.domain.valueObject.RUC;
import com.minerva.domain.valueObject.id.SupplierIdImpl;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Transactional
public class SupplierService extends Service implements SupplierUseCase {
    private final SupplierRepository supplierRepository;

    public SupplierService(UserRepository userRepository, CurrentUserProvider currentUserProvider,
                           SupplierRepository supplierRepository) {
        super(userRepository, currentUserProvider);
        this.supplierRepository = supplierRepository;
    }

    @Override
    public Result<Void> register(String supplierName, String ruc, String phoneNumber) {
        requirePermission(Permission.SUPPLIER_REGISTER, "registrar proveedores");
        try {
            Supplier supplier = new Supplier(supplierName, ruc, phoneNumber);
            if (supplierRepository.existsBySupplierName(supplier.getSupplierName())) {
                return Result.fail("Ya existe un proveedor con el mismo nombre.");
            }
            if (supplier.getRuc().isPresent() && supplierRepository.existsByRuc(supplier.getRuc().get())) {
                return Result.fail("Ya existe un proveedor con el mismo RUC.");
            }
            if (supplier.getPhoneNumber().isPresent()
                    && supplierRepository.existsByPhoneNumber(supplier.getPhoneNumber().get())) {
                return Result.fail("Ya existe un proveedor con el mismo número de teléfono.");
            }
            supplierRepository.save(supplier);
            registerUserAction(Permission.SUPPLIER_REGISTER, supplier.getId());
            return Result.success(null);
        } catch (DomainException exception) {
            return Result.fail(exception.getMessage());
        }
    }

    @Override
    public Supplier update(String supplierId, UpdateSupplierCommand command) {
        requirePermission(Permission.SUPPLIER_UPDATE, "editar proveedores");
        if (command == null || command.version() == null) {
            throw new IllegalArgumentException("La versión del proveedor es obligatoria.");
        }
        Supplier supplier = locked(supplierId);
        requireVersion(supplier.getVersion(), command.version());
        String previousName = supplier.getSupplierName().getValue();
        String previousRuc = supplier.getRuc().map(RUC::getValue).orElse(null);
        String previousPhone = supplier.getPhoneNumber().map(PhoneNumber::getValue).orElse(null);

        Result<Void> result = supplier.updateProfile(command.supplierName(), command.ruc(), command.phoneNumber());
        if (result.isFail()) throw new IllegalArgumentException(result.getMessage());
        if (!Objects.equals(previousName, supplier.getSupplierName().getValue())
                && supplierRepository.existsBySupplierName(supplier.getSupplierName())) {
            throw new ConflictException("Ya existe un proveedor con el mismo nombre.");
        }
        if (!Objects.equals(previousRuc, supplier.getRuc().map(RUC::getValue).orElse(null))
                && supplier.getRuc().isPresent() && supplierRepository.existsByRuc(supplier.getRuc().get())) {
            throw new ConflictException("Ya existe un proveedor con el mismo RUC.");
        }
        if (!Objects.equals(previousPhone, supplier.getPhoneNumber().map(PhoneNumber::getValue).orElse(null))
                && supplier.getPhoneNumber().isPresent()
                && supplierRepository.existsByPhoneNumber(supplier.getPhoneNumber().get())) {
            throw new ConflictException("Ya existe un proveedor con el mismo número de teléfono.");
        }
        supplierRepository.save(supplier);
        registerUserAction(Permission.SUPPLIER_UPDATE, supplier.getId());
        return supplierRepository.findById(supplier.getId()).orElse(supplier);
    }

    @Override
    public Supplier deactivate(String supplierId, Long version) {
        requirePermission(Permission.SUPPLIER_CHANGE_STATUS, "desactivar proveedores");
        Supplier supplier = locked(supplierId);
        requireVersion(supplier.getVersion(), version);
        Result<Void> result = supplier.deactivate();
        if (result.isFail()) throw new ConflictException(result.getMessage());
        supplierRepository.save(supplier);
        registerUserAction(Permission.SUPPLIER_CHANGE_STATUS, supplier.getId());
        return supplierRepository.findById(supplier.getId()).orElse(supplier);
    }

    @Override
    public Supplier reactivate(String supplierId, Long version) {
        requirePermission(Permission.SUPPLIER_CHANGE_STATUS, "reactivar proveedores");
        Supplier supplier = locked(supplierId);
        requireVersion(supplier.getVersion(), version);
        Result<Void> result = supplier.reactivate();
        if (result.isFail()) throw new ConflictException(result.getMessage());
        supplierRepository.save(supplier);
        registerUserAction(Permission.SUPPLIER_CHANGE_STATUS, supplier.getId());
        return supplierRepository.findById(supplier.getId()).orElse(supplier);
    }

    @Override
    public Result<Void> updatePhoneNumber(String supplierId, String phoneNumber) {
        requirePermission(Permission.SUPPLIER_UPDATE_PHONE_NUMBER, "actualizar el teléfono del proveedor");
        Supplier supplier = findSupplier(supplierId);
        Result<Void> result = supplier.updatePhoneNumber(phoneNumber);
        if (result.isFail()) return result;
        if (supplier.getPhoneNumber().isPresent()
                && supplierRepository.existsByPhoneNumber(supplier.getPhoneNumber().get())) {
            return Result.fail("Ya existe un proveedor con el mismo número de teléfono.");
        }
        supplierRepository.save(supplier);
        registerUserAction(Permission.SUPPLIER_UPDATE_PHONE_NUMBER, supplier.getId());
        return Result.success(null);
    }

    @Override
    public Result<Void> updateRuc(String supplierId, String ruc) {
        requirePermission(Permission.SUPPLIER_UPDATE_RUC, "actualizar el RUC del proveedor");
        Supplier supplier = findSupplier(supplierId);
        Result<Void> result = supplier.updateRuc(ruc);
        if (result.isFail()) return result;
        if (supplier.getRuc().isPresent() && supplierRepository.existsByRuc(supplier.getRuc().get())) {
            return Result.fail("Ya existe un proveedor con el mismo RUC.");
        }
        supplierRepository.save(supplier);
        registerUserAction(Permission.SUPPLIER_UPDATE_RUC, supplier.getId());
        return Result.success(null);
    }

    @Override
    public List<Supplier> findAll() {
        return findAll(false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Supplier> findAll(boolean includeInactive) {
        requirePermission(Permission.SUPPLIER_FIND_ALL, "buscar proveedores");
        if (includeInactive && getUserRole() != Role.ADMIN) {
            throw new UnauthorizedActionException("Solo un administrador puede consultar proveedores inactivos.");
        }
        List<Supplier> suppliers = includeInactive ? supplierRepository.findAll() : supplierRepository.findAllActive();
        registerUserAction(Permission.SUPPLIER_FIND_ALL,
                new CollectionAuditTarget(CollectionAuditTarget.Resource.SUPPLIERS));
        return suppliers;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Supplier> findById(String supplierId) {
        requirePermission(Permission.SUPPLIER_FIND_BY_ID, "buscar proveedores por ID");
        try {
            return supplierRepository.findById(SupplierIdImpl.fromString(supplierId)).map(supplier -> {
                registerUserAction(Permission.SUPPLIER_FIND_BY_ID, supplier.getId());
                return supplier;
            });
        } catch (DomainException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Supplier> findByRuc(String ruc) {
        requirePermission(Permission.SUPPLIER_FIND_BY_RUC, "buscar proveedores por RUC");
        try {
            return supplierRepository.findByRuc(new RUC(ruc)).map(supplier -> {
                registerUserAction(Permission.SUPPLIER_FIND_BY_RUC, supplier.getId());
                return supplier;
            });
        } catch (DomainException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Supplier> findByPhone(String phoneNumber) {
        requirePermission(Permission.SUPPLIER_FIND_BY_PHONE_NUMBER, "buscar proveedores por teléfono");
        try {
            return supplierRepository.findByPhone(new PhoneNumber(phoneNumber)).map(supplier -> {
                registerUserAction(Permission.SUPPLIER_FIND_BY_PHONE_NUMBER, supplier.getId());
                return supplier;
            });
        } catch (DomainException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }
    }

    private Supplier findSupplier(String value) {
        try {
            SupplierId id = SupplierIdImpl.fromString(value);
            return supplierRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado."));
        } catch (DomainException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }
    }

    private Supplier locked(String value) {
        try {
            return supplierRepository.findByIdForUpdate(SupplierIdImpl.fromString(value))
                    .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado."));
        } catch (DomainException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }
    }

    private void requireVersion(Long current, Long requested) {
        if (requested == null) throw new IllegalArgumentException("La versión del proveedor es obligatoria.");
        if (!Objects.equals(current, requested)) {
            throw new ConflictException("El proveedor fue modificado por otra operación. Recargá los datos.");
        }
    }

    private void requirePermission(Permission permission, String action) {
        if (getUserRole().lacksPermission(permission)) {
            throw new UnauthorizedActionException("El usuario no tiene permiso para " + action + ".");
        }
    }
}
