package com.terminko.backend.scheduling.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ScheduleRuleGroupRequest(
        @NotBlank @Size(max = 200) String name
) {
}
