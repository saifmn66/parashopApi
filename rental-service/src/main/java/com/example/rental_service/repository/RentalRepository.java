package com.example.rental_service.repository;

import com.example.rental_service.entity.Rental;
import com.example.rental_service.entity.RentalStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RentalRepository extends JpaRepository<Rental, Long> {

    @Query("SELECT r FROM Rental r JOIN FETCH r.material WHERE r.id = :id")
    Optional<Rental> findByIdWithMaterial(@Param("id") Long id);

    @Query("SELECT r FROM Rental r JOIN FETCH r.material WHERE r.customerId = :customerId ORDER BY r.createdAt DESC")
    List<Rental> findByCustomerIdOrderByCreatedAtDesc(@Param("customerId") String customerId);

    @Query("SELECT r FROM Rental r JOIN FETCH r.material ORDER BY r.createdAt DESC")
    List<Rental> findAllWithMaterialOrderByCreatedAtDesc();

    @Query("SELECT r FROM Rental r JOIN FETCH r.material WHERE r.status = :status ORDER BY r.createdAt DESC")
    List<Rental> findByStatusWithMaterialOrderByCreatedAtDesc(@Param("status") RentalStatus status);

    /**
     * Finds all rentals for a material whose period overlaps [startDate, endDate]
     * and that currently occupy inventory:
     * - CONFIRMED, ACTIVE, OVERDUE
     * - PENDING only if not expired (expiresAt is null or expiresAt > now)
     */
    @Query("""
            SELECT r FROM Rental r
            WHERE r.material.id = :materialId
              AND r.startDate <= :endDate
              AND r.endDate >= :startDate
              AND (:excludeRentalId IS NULL OR r.id <> :excludeRentalId)
              AND (
                  r.status IN (
                      com.example.rental_service.entity.RentalStatus.CONFIRMED,
                      com.example.rental_service.entity.RentalStatus.ACTIVE,
                      com.example.rental_service.entity.RentalStatus.OVERDUE
                  )
                  OR (
                      r.status = com.example.rental_service.entity.RentalStatus.PENDING
                      AND (r.expiresAt IS NULL OR r.expiresAt > :now)
                  )
              )
            """)
    List<Rental> findOverlappingOccupyingRentals(
            @Param("materialId") Long materialId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("now") LocalDateTime now,
            @Param("excludeRentalId") Long excludeRentalId
    );

    @Query("SELECT r FROM Rental r JOIN FETCH r.material WHERE r.status = com.example.rental_service.entity.RentalStatus.ACTIVE AND r.endDate < :today")
    List<Rental> findActiveRentalsPastEndDate(@Param("today") LocalDate today);
}
