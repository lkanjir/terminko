package com.terminko.backend.specializations;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SpecializationCreateRequest(
    @NotBlank @Size(max = 200) String name,
    @Size(max = 2000) String description
) {
}
