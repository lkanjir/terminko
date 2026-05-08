package com.terminko.backend.specializations;

import com.terminko.backend.shared.ApiEndpoints;
import com.terminko.backend.shared.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SpecializationController {

    private final SpecializationService specializationService;

    public SpecializationController(SpecializationService specializationService) {
        this.specializationService = specializationService;
    }

    @GetMapping(ApiEndpoints.Specializations.GetAll)
    PageResponse<SpecializationResponse> getAll(@PageableDefault(sort = "createdAt", direction = Sort.Direction.ASC) Pageable pageable){
        return specializationService.getAllSpecializations(pageable);
    }

}
