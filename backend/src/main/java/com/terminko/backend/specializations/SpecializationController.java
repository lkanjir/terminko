package com.terminko.backend.specializations;

import com.terminko.backend.shared.ApiEndpoints;
import com.terminko.backend.shared.PageResponse;
import com.terminko.backend.specializations.dtos.SpecializationCreateRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
public class SpecializationController {

    private final SpecializationService specializationService;

    public SpecializationController(SpecializationService specializationService) {
        this.specializationService = specializationService;
    }

    @GetMapping(ApiEndpoints.Specializations.GET_ALL)
    PageResponse<SpecializationResponse> getAll(@PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable){
        return specializationService.getAllSpecializations(pageable);
    }

    @GetMapping(ApiEndpoints.Specializations.GET_BY_ID)
    SpecializationResponse getById(@Valid @NotNull @Positive @PathVariable Long id){
        return specializationService.getSpecializationById(id);
    }

    @PostMapping(ApiEndpoints.Specializations.POST)
    ResponseEntity<SpecializationResponse > post(@Valid @RequestBody SpecializationCreateRequest request){
        var response = specializationService.createSpecialization(request);
        var location = URI.create(ApiEndpoints.Specializations.GET_ALL + "/" + response.id());
        return ResponseEntity.created(location).body(response);
    }

    @PutMapping(ApiEndpoints.Specializations.PUT)
    SpecializationResponse put(
        @Valid @NotNull @Positive @PathVariable Long id,
        @Valid @RequestBody SpecializationCreateRequest request
    ) {
        return specializationService.updateSpecialization(id, request);
    }

    @DeleteMapping(ApiEndpoints.Specializations.DELETE)
    ResponseEntity<Void> delete(@Valid @NotNull @Positive @PathVariable Long id) {
        specializationService.deleteSpecialization(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping(ApiEndpoints.Specializations.GET_COUNT)
    Long count(){
        return specializationService.getCount();
    }

}
