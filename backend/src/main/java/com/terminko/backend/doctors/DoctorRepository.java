package com.terminko.backend.doctors;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    @EntityGraph(attributePaths = {"specializations"})
    Page<Doctor> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"specializations"})
    List<Doctor> findByIsActiveTrue();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"specializations"})
    @Query("select d from Doctor d where d.id = :id")
    Optional<Doctor> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"specializations"})
    Optional<Doctor> findById(Long id);

    @EntityGraph(attributePaths = {"specializations"})
    Optional<Doctor> findByEmail(String email);
}
