package com.minerva.infrastructure.rest.controller;

import com.minerva.application.exceptions.ResourceNotFoundException;
import com.minerva.application.port.drivers.SupplierUseCase;
import com.minerva.domain.entities.supplier.Supplier;
import com.minerva.domain.services.Result;
import com.minerva.infrastructure.rest.exception.BadRequestException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/suppliers")
public class SupplierController {
    private final SupplierUseCase supplierService;

    public SupplierController(SupplierUseCase supplierService) {
        this.supplierService = supplierService;
    }

    @PostMapping
    public ResponseEntity<Void> registerSupplier(@Valid @RequestBody RegisterSupplierRequest request) {
        Result<Void> result = supplierService.register(request.supplierName(), request.ruc(), request.phoneNumber());
        if (result.isFail()) throw new BadRequestException(result.getMessage());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PatchMapping("/{supplierId}")
    public ResponseEntity<SupplierResponse> updateSupplier(
            @PathVariable String supplierId,
            @Valid @RequestBody UpdateSupplierRequest request) {
        Supplier updated = supplierService.update(supplierId, new SupplierUseCase.UpdateSupplierCommand(
                request.supplierName(), request.ruc(), request.phoneNumber(), request.version()));
        return ResponseEntity.ok(mapToResponse(updated));
    }

    @DeleteMapping("/{supplierId}")
    public ResponseEntity<SupplierResponse> deactivateSupplier(
            @PathVariable String supplierId,
            @RequestParam Long version) {
        return ResponseEntity.ok(mapToResponse(supplierService.deactivate(supplierId, version)));
    }

    @PostMapping("/{supplierId}/reactivate")
    public ResponseEntity<SupplierResponse> reactivateSupplier(
            @PathVariable String supplierId,
            @Valid @RequestBody VersionRequest request) {
        return ResponseEntity.ok(mapToResponse(supplierService.reactivate(supplierId, request.version())));
    }

    @PatchMapping("/{supplierId}/phone-number")
    public ResponseEntity<Void> updatePhoneNumber(
            @PathVariable String supplierId,
            @Valid @RequestBody UpdatePhoneRequest request) {
        Result<Void> result = supplierService.updatePhoneNumber(supplierId, request.phoneNumber());
        if (result.isFail()) throw new BadRequestException(result.getMessage());
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{supplierId}/ruc")
    public ResponseEntity<Void> updateRuc(
            @PathVariable String supplierId,
            @Valid @RequestBody UpdateRucRequest request) {
        Result<Void> result = supplierService.updateRuc(supplierId, request.ruc());
        if (result.isFail()) throw new BadRequestException(result.getMessage());
        return ResponseEntity.ok().build();
    }

    @GetMapping
    public ResponseEntity<List<SupplierResponse>> getAll(
            @RequestParam(defaultValue = "false") boolean includeInactive) {
        return ResponseEntity.ok(supplierService.findAll(includeInactive).stream().map(this::mapToResponse).toList());
    }

    @GetMapping("/{supplierId}")
    public ResponseEntity<SupplierResponse> findById(@PathVariable String supplierId) {
        return supplierService.findById(supplierId)
                .map(supplier -> ResponseEntity.ok(mapToResponse(supplier)))
                .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado."));
    }

    @GetMapping("/ruc/{ruc}")
    public ResponseEntity<SupplierResponse> findByRuc(@PathVariable String ruc) {
        return supplierService.findByRuc(ruc)
                .map(supplier -> ResponseEntity.ok(mapToResponse(supplier)))
                .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado."));
    }

    @GetMapping("/phone/{phoneNumber}")
    public ResponseEntity<SupplierResponse> findByPhone(@PathVariable String phoneNumber) {
        return supplierService.findByPhone(phoneNumber)
                .map(supplier -> ResponseEntity.ok(mapToResponse(supplier)))
                .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado."));
    }

    private SupplierResponse mapToResponse(Supplier supplier) {
        return new SupplierResponse(
                supplier.getId().getIdValueAsString(),
                supplier.getSupplierName().getValue(),
                supplier.getRuc().map(value -> value.getValue()).orElse(null),
                supplier.getPhoneNumber().map(value -> value.getValue()).orElse(null),
                supplier.getRegistrationDate().toString(),
                supplier.isActive(),
                supplier.getVersion()
        );
    }

    public record RegisterSupplierRequest(
            @NotBlank @Size(max = 100) String supplierName,
            @Pattern(regexp = "^$|\\d{11}$", message = "El RUC debe tener 11 dígitos") String ruc,
            @Pattern(regexp = "^$|\\d{9}$", message = "El teléfono debe tener 9 dígitos") String phoneNumber
    ) {}

    public record UpdateSupplierRequest(
            @NotBlank @Size(max = 100) String supplierName,
            @Pattern(regexp = "^$|\\d{11}$", message = "El RUC debe tener 11 dígitos") String ruc,
            @Pattern(regexp = "^$|\\d{9}$", message = "El teléfono debe tener 9 dígitos") String phoneNumber,
            @NotNull(message = "La versión es obligatoria") Long version
    ) {}

    public record UpdatePhoneRequest(
            @NotBlank @Pattern(regexp = "\\d{9}", message = "El teléfono debe tener 9 dígitos")
            String phoneNumber
    ) {}

    public record UpdateRucRequest(
            @NotBlank @Pattern(regexp = "\\d{11}", message = "El RUC debe tener 11 dígitos")
            String ruc
    ) {}

    public record VersionRequest(@NotNull(message = "La versión es obligatoria") Long version) {}

    public record SupplierResponse(
            String supplierId,
            String supplierName,
            String ruc,
            String phoneNumber,
            String registrationDate,
            boolean active,
            Long version
    ) {}
}
