package com.terminko.backend.doctors;

import com.terminko.backend.shared.ApiEndpoints;
import com.terminko.backend.shared.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DoctorController {
    private final DoctorService doctorService;
    public DoctorController(DoctorService doctorService){
        this.doctorService=doctorService;
    }
    @GetMapping(ApiEndpoints.Doctors.GET_ALL)
    PageResponse<DoctorResponse> getAll(@PageableDefault(sort = "createdAt", direction = Sort.Direction.ASC) Pageable pageable){
        return doctorService.getAllDoctors(pageable);
    }

    @GetMapping(ApiEndpoints.Doctors.GET_BY_ID)
    DoctorResponse getDoctorById(@Valid @NotNull @Positive @PathVariable Long id){
        return doctorService.getDoctorById(id);
    }
}
