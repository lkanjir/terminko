package com.terminko.backend.specializations;

import com.terminko.backend.shared.PageResponse;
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
}
