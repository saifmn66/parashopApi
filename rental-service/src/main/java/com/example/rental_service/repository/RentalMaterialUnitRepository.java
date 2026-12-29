package com.example.rental_service.repository;

import com.example.rental_service.entity.RentalMaterialUnit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RentalMaterialUnitRepository extends JpaRepository<RentalMaterialUnit, Long> {

    List<RentalMaterialUnit> findByMaterialIdOrderBySerialNumberAsc(Long materialId);

    boolean existsBySerialNumberIgnoreCase(String serialNumber);
}
