package com.terminko.backend.specializations;

import com.terminko.backend.shared.ApiEndpoints;
import com.terminko.backend.shared.PageResponse;
import com.terminko.backend.shared.exception.ResourceAlreadyExistsException;
import com.terminko.backend.shared.exception.ResourceNotFoundException;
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
    public SpecializationResponse createSpecialization(SpecializationCreateRequest request){
        specializationRepository.findByName(request.name())
                .ifPresent(_ -> {
                    throw new ResourceAlreadyExistsException("Specialization with that name already exists: " + request.name());
                });

        var specialization = specializationRepository.save(new Specialization(
                request.name(),
                request.description()
        ));

        return specializationMapper.toResponse(specialization);
    }
}
