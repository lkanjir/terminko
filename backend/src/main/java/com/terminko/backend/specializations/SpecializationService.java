package com.terminko.backend.specializations;

import com.terminko.backend.shared.PageResponse;
import com.terminko.backend.shared.exception.ResourceAlreadyExistsException;
import com.terminko.backend.shared.exception.ResourceNotFoundException;
import com.terminko.backend.specializations.dtos.SpecializationCreateRequest;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class SpecializationService {
    private final SpecializationRepository specializationRepository;
    private final SpecializationMapper specializationMapper;

    public SpecializationService(
        SpecializationRepository specializationRepository,
        SpecializationMapper specializationMapper
    ) {
        this.specializationRepository = specializationRepository;
        this.specializationMapper = specializationMapper;
    }

    public PageResponse<SpecializationResponse> getAllSpecializations(Pageable pageable) {
        Page<SpecializationResponse> page = specializationRepository.findAll(pageable).map(specializationMapper::toResponse);
        return PageResponse.from(page);
    }

    public SpecializationResponse getSpecializationById(Long id){
        return specializationRepository.findById(id).map(specializationMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Specialization not found: " + id));
    }

    @Transactional
    public SpecializationResponse createSpecialization(SpecializationCreateRequest request) {
        specializationRepository.findByName(request.name())
            .ifPresent(existing -> {
                throw new ResourceAlreadyExistsException(
                    "Specialization with that name already exists: " + request.name()
                );
            });

        var specialization = specializationRepository.save(new Specialization(
            request.name(),
            request.description()
        ));

        return specializationMapper.toResponse(specialization);
    }

    @Transactional
    public SpecializationResponse updateSpecialization(Long id, SpecializationCreateRequest request) {
        var specialization = specializationRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Specialization not found: " + id));

        if (!specialization.getName().equals(request.name())
            && specializationRepository.existsByNameAndIdNot(request.name(), id)) {
            throw new ResourceAlreadyExistsException(
                "Specialization with that name already exists: " + request.name()
            );
        }

        specialization.update(request.name(), request.description());

        return specializationMapper.toResponse(specialization);
    }

    @Transactional
    public void deleteSpecialization(Long id) {
        var specialization = specializationRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Specialization not found: " + id));

        specializationRepository.delete(specialization);
    }

    public Long getCount() {
        return specializationRepository.count();
    }
}
