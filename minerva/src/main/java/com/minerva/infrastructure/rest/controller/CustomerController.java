package com.minerva.infrastructure.rest.controller;

import com.minerva.application.exceptions.ResourceNotFoundException;
import com.minerva.application.port.drivers.CustomerUseCase;
import com.minerva.domain.entities.customer.Customer;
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
@RequestMapping("/api/v1/customers")
public class CustomerController {
    private final CustomerUseCase customerService;

    public CustomerController(CustomerUseCase customerService) {
        this.customerService = customerService;
    }

    @PostMapping
    public ResponseEntity<Void> registerCustomer(@Valid @RequestBody RegisterCustomerRequest request) {
        Result<Void> result = customerService.registerCustomer(request.fullName(), request.phoneNumber());
        if (result.isFail()) throw new BadRequestException(result.getMessage());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PatchMapping("/{customerId}")
    public ResponseEntity<CustomerResponse> updateCustomer(
            @PathVariable String customerId,
            @Valid @RequestBody UpdateCustomerRequest request) {
        Customer updated = customerService.updateCustomer(customerId, new CustomerUseCase.UpdateCustomerCommand(
                request.fullName(), request.phoneNumber(), request.businessName(), request.legalName(), request.ruc(),
                request.address(), request.defaultDeliveryAddress(), request.defaultDeliveryContact(),
                request.defaultDeliveryPhone(), request.version()));
        return ResponseEntity.ok(toResponse(updated));
    }

    @DeleteMapping("/{customerId}")
    public ResponseEntity<CustomerResponse> deactivateCustomer(
            @PathVariable String customerId,
            @RequestParam Long version) {
        return ResponseEntity.ok(toResponse(customerService.deactivateCustomer(customerId, version)));
    }

    @PostMapping("/{customerId}/reactivate")
    public ResponseEntity<CustomerResponse> reactivateCustomer(
            @PathVariable String customerId,
            @Valid @RequestBody VersionRequest request) {
        return ResponseEntity.ok(toResponse(customerService.reactivateCustomer(customerId, request.version())));
    }

    @PatchMapping("/{customerId}/phone-number")
    public ResponseEntity<Void> updatePhoneNumber(
            @PathVariable String customerId,
            @Valid @RequestBody UpdatePhoneRequest request) {
        Result<Void> result = customerService.updatePhoneNumber(customerId, request.newPhoneNumber());
        if (result.isFail()) throw new BadRequestException(result.getMessage());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{customerId}")
    public ResponseEntity<CustomerResponse> findById(@PathVariable String customerId) {
        return customerService.findCustomerById(customerId)
                .map(customer -> ResponseEntity.ok(toResponse(customer)))
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado."));
    }

    @GetMapping
    public ResponseEntity<List<CustomerResponse>> getAllCustomers(
            @RequestParam(defaultValue = "false") boolean includeInactive) {
        return ResponseEntity.ok(customerService.getAllCustomers(includeInactive).stream().map(this::toResponse).toList());
    }

    @GetMapping("/search")
    public ResponseEntity<CustomerResponse> findByPhoneNumber(@RequestParam String phoneNumber) {
        return customerService.findCustomerByPhoneNumber(phoneNumber)
                .map(customer -> ResponseEntity.ok(toResponse(customer)))
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado."));
    }

    private CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(
                customer.getId().getIdValueAsString(),
                customer.getFullName().getValue(),
                customer.getPhoneNumber().map(phone -> phone.getValue()).orElse(null),
                customer.getRegistrationDate().toString(),
                customer.getBusinessName().orElse(null),
                customer.getLegalName().orElse(null),
                customer.getRuc().orElse(null),
                customer.getAddress().orElse(null),
                customer.getDefaultDeliveryAddress().orElse(null),
                customer.getDefaultDeliveryContact().orElse(null),
                customer.getDefaultDeliveryPhone().orElse(null),
                customer.isActive(),
                customer.getVersion()
        );
    }

    public record RegisterCustomerRequest(
            @NotBlank(message = "El nombre es obligatorio") @Size(max = 100) String fullName,
            @Pattern(regexp = "^$|\\d{9}$", message = "El teléfono debe tener 9 dígitos") String phoneNumber
    ) {}

    public record UpdateCustomerRequest(
            @NotBlank(message = "El nombre es obligatorio") @Size(max = 100) String fullName,
            @Pattern(regexp = "^$|\\d{9}$", message = "El teléfono debe tener 9 dígitos") String phoneNumber,
            @Size(max = 150) String businessName,
            @Size(max = 150) String legalName,
            @Pattern(regexp = "^$|\\d{11}$", message = "El RUC debe tener 11 dígitos") String ruc,
            @Size(max = 255) String address,
            @Size(max = 255) String defaultDeliveryAddress,
            @Size(max = 150) String defaultDeliveryContact,
            @Size(max = 20) String defaultDeliveryPhone,
            @NotNull(message = "La versión es obligatoria") Long version
    ) {}

    public record UpdatePhoneRequest(
            @NotBlank(message = "El número de teléfono es obligatorio")
            @Pattern(regexp = "\\d{9}", message = "El teléfono debe tener 9 dígitos")
            String newPhoneNumber
    ) {}

    public record VersionRequest(@NotNull(message = "La versión es obligatoria") Long version) {}

    public record CustomerResponse(
            String customerId,
            String fullName,
            String phoneNumber,
            String registrationDate,
            String businessName,
            String legalName,
            String ruc,
            String address,
            String defaultDeliveryAddress,
            String defaultDeliveryContact,
            String defaultDeliveryPhone,
            boolean active,
            Long version
    ) {}
}
