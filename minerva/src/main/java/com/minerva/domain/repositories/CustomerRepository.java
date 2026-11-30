package com.minerva.domain.repositories;


import com.minerva.domain.entities.customer.Customer;
import com.minerva.domain.entities.customer.CustomerId;
import com.minerva.domain.valueObject.FullName;
import com.minerva.domain.valueObject.PhoneNumber;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface CustomerRepository {
    void save(Customer customer);
    boolean existsById(CustomerId id);
    boolean existsByFullName(FullName fullName);
    boolean existsByPhoneNumber(PhoneNumber phoneNumber);
    boolean existsByRuc(String ruc);
    Optional<Customer> findById(CustomerId id);
    default Optional<Customer> findByIdForUpdate(CustomerId id) { return findById(id); }
    default Optional<Customer> findActiveByIdForUpdate(CustomerId id) { return findById(id).filter(Customer::isActive); }
    Optional<Customer> findByPhoneNumber(PhoneNumber phoneNumber);
    List<Customer> findAll();
    default List<Customer> findAllActive() { return findAll().stream().filter(Customer::isActive).toList(); }

    default List<Customer> findAllByIds(Set<CustomerId> ids) {
        return ids.stream().map(this::findById).flatMap(Optional::stream).toList();
    }

}
