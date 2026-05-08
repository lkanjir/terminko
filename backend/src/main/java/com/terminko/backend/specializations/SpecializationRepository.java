package com.terminko.backend.specializations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpecializationRepository extends JpaRepository<Specialization, Long> {

    Optional<Specialization> findByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);
}
