package com.terminko.backend.doctors;

import com.terminko.backend.shared.PageResponse;
import com.terminko.backend.shared.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DoctorService {
    private final DoctorRepository doctorRepository;
    private final DoctorMapper doctorMapper;

    public DoctorService(DoctorRepository doctorRepository, DoctorMapper doctorMapper){
        this.doctorRepository=doctorRepository;
        this.doctorMapper = doctorMapper;
    }

    public PageResponse<DoctorResponse> getAllDoctors(Pageable pageable){
        Page<DoctorResponse> page = doctorRepository.findAll(pageable).map(doctorMapper::toResponse);
        return PageResponse.from(page);
    }

    public DoctorResponse getDoctorById(Long id){
        return doctorRepository.findById(id).map(doctorMapper::toResponse).orElseThrow(()-> new ResourceNotFoundException("Doctor "+id+" not found"));
    }

    @Transactional
    public DoctorResponse createDoctor(DoctorCreateRequest doctorCreateRequest){
       var doctor = doctorRepository.save(
               new Doctor(doctorCreateRequest.fullName(),doctorCreateRequest.address(),doctorCreateRequest.specialization()));

       return doctorMapper.toResponse(doctor);
    }

    @Transactional
    public DoctorResponse updateDoctor(Long id, DoctorCreateRequest doctorCreateRequest){
        var doctor = doctorRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("Doctor "+id+" not found"));
        doctor.update(doctorCreateRequest.fullName(), doctorCreateRequest.address(), doctorCreateRequest.specialization());
        return doctorMapper.toResponse(doctor);

    }

    @Transactional
    public void deleteDoctor(Long id){
        var doctor = doctorRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("Doctor "+id+" not found"));
        doctorRepository.delete(doctor);
    }

}
