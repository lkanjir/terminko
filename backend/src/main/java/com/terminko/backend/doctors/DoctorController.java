package com.terminko.backend.doctors;

import com.terminko.backend.shared.ApiEndpoints;
import com.terminko.backend.shared.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

@RestController
public class DoctorController {
    private final DoctorService doctorService;
    public DoctorController(DoctorService doctorService){
        this.doctorService=doctorService;
    }
    @GetMapping(ApiEndpoints.Doctors.GET_ALL)
    PageResponse<DoctorResponse> getAll(@PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable){
        return doctorService.getAllDoctors(pageable);
    }

    @GetMapping(ApiEndpoints.Doctors.GET_BY_ID)
    DoctorResponse getDoctorById(@Valid @NotNull @Positive @PathVariable Long id){
        return doctorService.getDoctorById(id);
    }

    @PostMapping(ApiEndpoints.Doctors.CREATE)
    DoctorResponse createDoctor(@Valid @RequestBody DoctorCreateRequest doctorCreateRequest){
        return doctorService.createDoctor(doctorCreateRequest);
    }

    @PutMapping(ApiEndpoints.Doctors.PUT)
    DoctorResponse updateDoctor(@Valid @Positive @NotNull @PathVariable Long id,@Valid @RequestBody DoctorCreateRequest doctorCreateRequest){
        return doctorService.updateDoctor(id,doctorCreateRequest);
    }

    @PatchMapping(ApiEndpoints.Doctors.ACTIVE)
    DoctorResponse updateActive(@Valid @Positive @NotNull @PathVariable Long id,
                                @Valid @RequestBody DoctorActiveUpdateRequest request) {
        return doctorService.updateActive(id, request.active());
    }

    @DeleteMapping(ApiEndpoints.Doctors.GET_BY_ID)
    void deleteDoctor(@Valid @Positive @NotNull @PathVariable Long id){
        doctorService.deleteDoctor(id);
    }

    @GetMapping(ApiEndpoints.Doctors.GET_COUNT)
    Long count(){
        return doctorService.getCount();
    }

    @GetMapping(ApiEndpoints.Doctors.GET_WORKING_COUNT)
    Long workingCount() {
        return doctorService.getWorkingCount();
    }

    @GetMapping(ApiEndpoints.Doctors.GET_ON_LEAVE_COUNT)
    Long onLeaveCount() {
        return doctorService.getOnLeaveCount();
    }
}
