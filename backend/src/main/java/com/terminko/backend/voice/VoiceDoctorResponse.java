package com.terminko.backend.voice;

import java.util.List;

public record VoiceDoctorResponse(
        Long id,
        String fullName,
        String address,
        String email,
        String phoneNumber,
        List<String> specializations
) {
}
