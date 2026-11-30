package com.minerva.application.service;

import com.minerva.application.exceptions.ConflictException;
import com.minerva.application.exceptions.ResourceNotFoundException;
import com.minerva.application.exceptions.UnauthorizedActionException;
import com.minerva.application.port.driven.CurrentUserProvider;
import com.minerva.application.port.drivers.CustomerUseCase;
import com.minerva.domain.constants.Permission;
import com.minerva.domain.constants.Role;
import com.minerva.domain.entities.auditEvent.CollectionAuditTarget;
import com.minerva.domain.entities.customer.Customer;
import com.minerva.domain.entities.customer.CustomerId;
import com.minerva.domain.exceptions.DomainException;
import com.minerva.domain.repositories.CustomerRepository;
import com.minerva.domain.repositories.UserRepository;
import com.minerva.domain.services.Result;
import com.minerva.domain.valueObject.PhoneNumber;
import com.minerva.domain.valueObject.id.CustomerIdImpl;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Transactional
public class CustomerService extends Service implements CustomerUseCase {
    private final CustomerRepository customerRepository;

    public CustomerService(UserRepository userRepository, CurrentUserProvider currentUserProvider,
                           CustomerRepository customerRepository) {
        super(userRepository, currentUserProvider);
        this.customerRepository = customerRepository;
    }

    @Override
    public Result<Void> registerCustomer(String fullName, String phoneNumber) {
        requirePermission(Permission.CUSTOMER_REGISTER, "registrar clientes");
        try {
            Customer customer = new Customer(fullName, phoneNumber);
            if (customerRepository.existsByFullName(customer.getFullName())) {
                return Result.fail("Ya existe un cliente con el mismo nombre.");
            }
            if (customer.getPhoneNumber().isPresent()
                    && customerRepository.existsByPhoneNumber(customer.getPhoneNumber().get())) {
                return Result.fail("Ya existe un cliente con el mismo número de teléfono.");
            }
            customerRepository.save(customer);
            registerUserAction(Permission.CUSTOMER_REGISTER, customer.getId());
            return Result.success(null);
        } catch (DomainException exception) {
            return Result.fail(exception.getMessage());
        }
    }

    @Override
    public Customer updateCustomer(String customerId, UpdateCustomerCommand command) {
        requirePermission(Permission.CUSTOMER_UPDATE, "editar clientes");
        if (command == null || command.version() == null) {
            throw new IllegalArgumentException("La versión del cliente es obligatoria.");
        }
        Customer customer = locked(customerId);
        requireVersion(customer.getVersion(), command.version());
        String previousName = customer.getFullName().getValue();
        String previousPhone = customer.getPhoneNumber().map(PhoneNumber::getValue).orElse(null);
        String previousRuc = customer.getRuc().orElse(null);

        Result<Void> result = customer.updateProfile(
                command.fullName(), command.phoneNumber(), command.businessName(), command.legalName(), command.ruc(),
                command.address(), command.defaultDeliveryAddress(), command.defaultDeliveryContact(),
                command.defaultDeliveryPhone());
        if (result.isFail()) throw new IllegalArgumentException(result.getMessage());
        if (!Objects.equals(previousName, customer.getFullName().getValue())
                && customerRepository.existsByFullName(customer.getFullName())) {
            throw new ConflictException("Ya existe un cliente con el mismo nombre.");
        }
        if (!Objects.equals(previousPhone, customer.getPhoneNumber().map(PhoneNumber::getValue).orElse(null))
                && customer.getPhoneNumber().isPresent()
                && customerRepository.existsByPhoneNumber(customer.getPhoneNumber().get())) {
            throw new ConflictException("Ya existe un cliente con el mismo número de teléfono.");
        }
        if (!Objects.equals(previousRuc, customer.getRuc().orElse(null))
                && customer.getRuc().isPresent() && customerRepository.existsByRuc(customer.getRuc().get())) {
            throw new ConflictException("Ya existe un cliente con el mismo RUC.");
        }
        customerRepository.save(customer);
        registerUserAction(Permission.CUSTOMER_UPDATE, customer.getId());
        return customerRepository.findById(customer.getId()).orElse(customer);
    }

    @Override
    public Customer deactivateCustomer(String customerId, Long version) {
        requirePermission(Permission.CUSTOMER_CHANGE_STATUS, "desactivar clientes");
        Customer customer = locked(customerId);
        requireVersion(customer.getVersion(), version);
        Result<Void> result = customer.deactivate();
        if (result.isFail()) throw new ConflictException(result.getMessage());
        customerRepository.save(customer);
        registerUserAction(Permission.CUSTOMER_CHANGE_STATUS, customer.getId());
        return customerRepository.findById(customer.getId()).orElse(customer);
    }

    @Override
    public Customer reactivateCustomer(String customerId, Long version) {
        requirePermission(Permission.CUSTOMER_CHANGE_STATUS, "reactivar clientes");
        Customer customer = locked(customerId);
        requireVersion(customer.getVersion(), version);
        Result<Void> result = customer.reactivate();
        if (result.isFail()) throw new ConflictException(result.getMessage());
        customerRepository.save(customer);
        registerUserAction(Permission.CUSTOMER_CHANGE_STATUS, customer.getId());
        return customerRepository.findById(customer.getId()).orElse(customer);
    }

    @Override
    public Result<Void> updatePhoneNumber(String customerId, String newPhoneNumber) {
        requirePermission(Permission.CUSTOMER_UPDATE_PHONE_NUMBER, "actualizar el número de teléfono del cliente");
        Customer customer = findCustomer(customerId);
        Result<Void> result = customer.updatePhoneNumber(newPhoneNumber);
        if (result.isFail()) return result;
        if (customer.getPhoneNumber().isPresent()
                && customerRepository.existsByPhoneNumber(customer.getPhoneNumber().get())) {
            return Result.fail("Ya existe un cliente con el mismo número de teléfono.");
        }
        customerRepository.save(customer);
        registerUserAction(Permission.CUSTOMER_UPDATE_PHONE_NUMBER, customer.getId());
        return Result.success(null);
    }

    @Override
    public Result<Void> removePhoneNumber(String customerId) {
        requirePermission(Permission.CUSTOMER_UPDATE_PHONE_NUMBER, "eliminar el número de teléfono del cliente");
        Customer customer = findCustomer(customerId);
        Result<Void> result = customer.removePhoneNumber();
        if (result.isFail()) return result;
        customerRepository.save(customer);
        registerUserAction(Permission.CUSTOMER_UPDATE_PHONE_NUMBER, customer.getId());
        return Result.success(null);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Customer> findCustomerById(String customerId) {
        requirePermission(Permission.CUSTOMER_FIND_BY_ID, "buscar clientes por ID");
        try {
            return customerRepository.findById(CustomerIdImpl.fromString(customerId)).map(customer -> {
                registerUserAction(Permission.CUSTOMER_FIND_BY_ID, customer.getId());
                return customer;
            });
        } catch (DomainException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Customer> findCustomerByPhoneNumber(String phoneNumber) {
        requirePermission(Permission.CUSTOMER_FIND_BY_PHONE_NUMBER, "buscar clientes por número de teléfono");
        try {
            return customerRepository.findByPhoneNumber(new PhoneNumber(phoneNumber)).map(customer -> {
                registerUserAction(Permission.CUSTOMER_FIND_BY_PHONE_NUMBER, customer.getId());
                return customer;
            });
        } catch (DomainException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }
    }

    @Override
    public List<Customer> getAllCustomers() {
        return getAllCustomers(false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Customer> getAllCustomers(boolean includeInactive) {
        requirePermission(Permission.CUSTOMER_GET_ALL, "obtener clientes");
        if (includeInactive && getUserRole() != Role.ADMIN) {
            throw new UnauthorizedActionException("Solo un administrador puede consultar clientes inactivos.");
        }
        List<Customer> customers = includeInactive ? customerRepository.findAll() : customerRepository.findAllActive();
        registerUserAction(Permission.CUSTOMER_GET_ALL,
                new CollectionAuditTarget(CollectionAuditTarget.Resource.CUSTOMERS));
        return customers;
    }

    private Customer findCustomer(String value) {
        try {
            CustomerId id = CustomerIdImpl.fromString(value);
            return customerRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado."));
        } catch (DomainException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }
    }

    private Customer locked(String value) {
        try {
            return customerRepository.findByIdForUpdate(CustomerIdImpl.fromString(value))
                    .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado."));
        } catch (DomainException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }
    }

    private void requireVersion(Long current, Long requested) {
        if (requested == null) throw new IllegalArgumentException("La versión del cliente es obligatoria.");
        if (!Objects.equals(current, requested)) {
            throw new ConflictException("El cliente fue modificado por otra operación. Recargá los datos.");
        }
    }

    private void requirePermission(Permission permission, String action) {
        if (getUserRole().lacksPermission(permission)) {
            throw new UnauthorizedActionException("El usuario no tiene permiso para " + action + ".");
        }
    }
}
