package com.terminko.backend.scheduling.services;

import com.terminko.backend.scheduling.dtos.AppointmentCreateRequest;
import com.terminko.backend.scheduling.entity.AppointmentSource;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

final class AppointmentCreateFingerprint {
    private AppointmentCreateFingerprint() {
    }

    static String of(AppointmentCreateRequest request, AppointmentSource verifiedSource) {
        try {
            var bytes = new ByteArrayOutputStream();
            try (var out = new DataOutputStream(bytes)) {
                write(out, request.doctorId());
                write(out, request.startsAt() == null ? null : request.startsAt().toInstant());
                write(out, request.durationMinutes());
                write(out, normalize(request.patientName()));
                write(out, normalize(request.patientPhone()));
                write(out, normalize(request.patientEmail()));
                write(out, normalize(request.reason()));
                write(out, request.callId());
                write(out, request.source());
                write(out, verifiedSource);
                write(out, request.status());
            }
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes.toByteArray()));
        } catch (IOException | NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Cannot fingerprint appointment request", ex);
        }
    }

    private static void write(DataOutputStream out, Object value) throws IOException {
        if (value == null) {
            out.writeInt(-1);
            return;
        }
        var bytes = value.toString().getBytes(StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.write(bytes);
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
