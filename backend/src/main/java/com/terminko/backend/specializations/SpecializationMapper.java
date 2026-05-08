package com.terminko.backend.specializations;

import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface SpecializationMapper {
    SpecializationResponse toResponse(Specialization specialization);
}
