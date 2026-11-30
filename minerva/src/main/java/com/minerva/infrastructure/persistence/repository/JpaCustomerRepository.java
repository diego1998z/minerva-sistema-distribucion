package com.minerva.infrastructure.persistence.repository;

import com.minerva.infrastructure.persistence.entity.CustomerEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface JpaCustomerRepository extends JpaRepository<CustomerEntity, UUID> {
    boolean existsByFullName(String fullName);
    boolean existsByPhoneNumber(String phoneNumber);
    boolean existsByRuc(String ruc);
    Optional<CustomerEntity> findByPhoneNumber(String phoneNumber);
    Optional<CustomerEntity> findByRuc(String ruc);
    List<CustomerEntity> findByCustomerIdIn(Collection<UUID> customerIds);
    List<CustomerEntity> findAllByActiveTrueOrderByFullNameAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select customer from CustomerEntity customer where customer.customerId = :id")
    Optional<CustomerEntity> findByIdForUpdate(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select customer from CustomerEntity customer where customer.customerId = :id and customer.active = true")
    Optional<CustomerEntity> findActiveByIdForUpdate(@Param("id") UUID id);
}

