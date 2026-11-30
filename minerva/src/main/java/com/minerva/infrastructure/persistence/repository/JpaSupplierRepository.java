package com.minerva.infrastructure.persistence.repository;

import com.minerva.infrastructure.persistence.entity.SupplierEntity;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;
public interface JpaSupplierRepository extends JpaRepository<SupplierEntity, UUID> {
    Optional<SupplierEntity> findByRuc(String ruc);
    Optional<SupplierEntity> findByPhoneNumber(String phoneNumber);
    boolean existsByRuc(String ruc);
    boolean existsByPhoneNumber(String phoneNumber);
    boolean existsBySupplierName(String supplierName);
    Optional<SupplierEntity> findBySupplierName(String supplierName);
    List<SupplierEntity> findAllByActiveTrueOrderBySupplierNameAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select supplier from SupplierEntity supplier where supplier.supplierId = :id")
    Optional<SupplierEntity> findByIdForUpdate(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select supplier from SupplierEntity supplier where supplier.supplierId = :id and supplier.active = true")
    Optional<SupplierEntity> findActiveByIdForUpdate(@Param("id") UUID id);
}
