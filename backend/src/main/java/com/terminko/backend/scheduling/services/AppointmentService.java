package com.terminko.backend.scheduling.services;

import com.terminko.backend.calls.entity.Call;
import com.terminko.backend.calls.repos.CallRepository;
import com.terminko.backend.doctors.Doctor;
import com.terminko.backend.doctors.DoctorRepository;
import com.terminko.backend.scheduling.dtos.AppointmentCreateRequest;
import com.terminko.backend.scheduling.dtos.AppointmentDetailsUpdateRequest;
import com.terminko.backend.scheduling.dtos.AppointmentResponse;
import com.terminko.backend.scheduling.dtos.AppointmentRescheduleRequest;
import com.terminko.backend.scheduling.entity.Appointment;
import com.terminko.backend.scheduling.entity.AppointmentSource;
import com.terminko.backend.scheduling.entity.AppointmentStatus;
import com.terminko.backend.scheduling.notifications.AppointmentEmailEvent;
import com.terminko.backend.scheduling.repos.AppointmentRepository;
import com.terminko.backend.scheduling.repos.DoctorAvailabilityWindowRepository;
import com.terminko.backend.shared.exception.BusinessValidationException;
import com.terminko.backend.shared.exception.ResourceAlreadyExistsException;
import com.terminko.backend.shared.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class AppointmentService {
    private static final List<AppointmentStatus> BLOCKING_STATUSES = List.of(
            AppointmentStatus.PENDING,
            AppointmentStatus.CONFIRMED
    );

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final CallRepository callRepository;
    private final DoctorAvailabilityWindowRepository availabilityWindowRepository;
    private final SchedulingMapper mapper;
    private final TransactionOperations transactionOperations;
    private final ApplicationEventPublisher eventPublisher;

    @Autowired
    public AppointmentService(
            AppointmentRepository appointmentRepository,
            DoctorRepository doctorRepository,
            CallRepository callRepository,
            DoctorAvailabilityWindowRepository availabilityWindowRepository,
            SchedulingMapper mapper,
            PlatformTransactionManager transactionManager,
            ApplicationEventPublisher eventPublisher
    ) {
        this(
                appointmentRepository,
                doctorRepository,
                callRepository,
                availabilityWindowRepository,
                mapper,
                new TransactionTemplate(transactionManager),
                eventPublisher
        );
    }

    AppointmentService(
            AppointmentRepository appointmentRepository,
            DoctorRepository doctorRepository,
            CallRepository callRepository,
            DoctorAvailabilityWindowRepository availabilityWindowRepository,
            SchedulingMapper mapper,
            TransactionOperations transactionOperations
    ) {
        this(appointmentRepository, doctorRepository, callRepository, availabilityWindowRepository,
                mapper, transactionOperations, event -> {});
    }

    AppointmentService(
            AppointmentRepository appointmentRepository,
            DoctorRepository doctorRepository,
            CallRepository callRepository,
            DoctorAvailabilityWindowRepository availabilityWindowRepository,
            SchedulingMapper mapper,
            TransactionOperations transactionOperations,
            ApplicationEventPublisher eventPublisher
    ) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.callRepository = callRepository;
        this.availabilityWindowRepository = availabilityWindowRepository;
        this.mapper = mapper;
        this.transactionOperations = transactionOperations;
        this.eventPublisher = eventPublisher;
    }

    public AppointmentResponse createAppointment(AppointmentCreateRequest request) {
        return createAppointment(request, request.source() == null ? AppointmentSource.API : request.source());
    }

    public AppointmentResponse createAppointment(AppointmentCreateRequest request, AppointmentSource verifiedSource) {
        var initialStatus = request.status() == null ? AppointmentStatus.CONFIRMED : request.status();
        if (!BLOCKING_STATUSES.contains(initialStatus))
            throw new BusinessValidationException("New appointment status must be PENDING or CONFIRMED.");
        try {
            return transactionOperations.execute(status -> createAppointmentInTransaction(request, verifiedSource));
        } catch (DataIntegrityViolationException ex) {
            var idempotencyKey = normalize(request.idempotencyKey());
            if (idempotencyKey != null) {
                var existing = transactionOperations.execute(status -> findExistingIdempotentAppointment(request, idempotencyKey, verifiedSource));
                if (existing.isPresent()) return mapper.toResponse(existing.get());
            }
            throw new ResourceAlreadyExistsException("Requested appointment conflicts with existing data.");
        }
    }

    public AppointmentResponse rescheduleAppointment(Long id, AppointmentRescheduleRequest request) {
        try {
            return transactionOperations.execute(status -> rescheduleInTransaction(id, request));
        } catch (DataIntegrityViolationException ex) {
            throw new ResourceAlreadyExistsException("Requested appointment conflicts with existing data.");
        }
    }

    private AppointmentResponse rescheduleInTransaction(Long id, AppointmentRescheduleRequest request) {
        // Match the lock order used by booking and schedule changes: doctor first, appointment second.
        var doctor = getDoctorForUpdate(request.doctorId());
        var appointment = appointmentRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found: " + id));
        if (appointment.getStatus() != AppointmentStatus.PENDING && appointment.getStatus() != AppointmentStatus.CONFIRMED)
            throw new BusinessValidationException("Only pending or confirmed appointments can be rescheduled.");

        var duration = request.durationMinutes() == null
                ? Math.toIntExact(ChronoUnit.MINUTES.between(appointment.getStartsAt(), appointment.getEndsAt()))
                : request.durationMinutes();
        SchedulingValidation.validateDuration(duration);

        if (appointment.getDoctor().getId().equals(doctor.getId())
                && appointment.getStartsAt().isEqual(request.startsAt())
                && appointment.getEndsAt().isEqual(request.startsAt().plusMinutes(duration)))
            return mapper.toResponse(appointment);

        if (!doctor.isActive())
            throw new BusinessValidationException("Doctor is inactive.");

        var localStart = request.startsAt().atZoneSameInstant(ZoneId.of(doctor.getTimeZone()));
        SchedulingValidation.validateSlotAligned(localStart.getMinute(), localStart.getSecond(), localStart.getNano());
        var startsAt = request.startsAt();
        var endsAt = startsAt.plusMinutes(duration);
        if (!availabilityWindowRepository.containsAppointmentRange(doctor.getId(), startsAt, endsAt))
            throw new BusinessValidationException("Requested appointment is outside doctor availability.");
        if (appointmentRepository.hasBlockingOverlapExcluding(id, doctor.getId(), BLOCKING_STATUSES, startsAt, endsAt))
            throw new ResourceAlreadyExistsException("Requested appointment overlaps an existing booking.");

        appointment.reschedule(doctor, startsAt, endsAt, localStart.toLocalDate());
        var saved = appointmentRepository.saveAndFlush(appointment);
        if (saved.getStatus() == AppointmentStatus.CONFIRMED) {
            publishEmail(saved, AppointmentEmailEvent.Type.RESCHEDULED);
        }
        return mapper.toResponse(saved);
    }

    private AppointmentResponse createAppointmentInTransaction(AppointmentCreateRequest request, AppointmentSource verifiedSource) {
        var idempotencyKey = normalize(request.idempotencyKey());
        var doctor = getDoctorForUpdate(request.doctorId());
        var duration = request.durationMinutes() == null ? doctor.getDefaultAppointmentMinutes() : request.durationMinutes();
        SchedulingValidation.validateDuration(duration);

        if (idempotencyKey != null) {
            var existing = appointmentRepository.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                validateIdempotentReplay(existing.get(), request, doctor, duration, verifiedSource);
                return mapper.toResponse(existing.get());
            }
        }

        if (!doctor.isActive())
            throw new BusinessValidationException("Doctor is inactive.");

        var zone = ZoneId.of(doctor.getTimeZone());
        var localStart = request.startsAt().atZoneSameInstant(zone);
        SchedulingValidation.validateSlotAligned(localStart.getMinute(), localStart.getSecond(), localStart.getNano());

        var startsAt = request.startsAt();
        var endsAt = startsAt.plusMinutes(duration);
        var localDate = localStart.toLocalDate();

        if (!availabilityWindowRepository.containsAppointmentRange(doctor.getId(), startsAt, endsAt))
            throw new BusinessValidationException("Requested appointment is outside doctor availability.");

        if (appointmentRepository.hasBlockingOverlap(doctor.getId(), BLOCKING_STATUSES, startsAt, endsAt))
            throw new ResourceAlreadyExistsException("Requested appointment overlaps an existing booking.");

        var call = request.callId() == null ? null : getCall(request.callId());
        var status = request.status() == null ? AppointmentStatus.CONFIRMED : request.status();

        var appointment = new Appointment(
                doctor,
                call,
                normalize(request.patientName()),
                normalize(request.patientPhone()),
                normalize(request.reason()),
                verifiedSource,
                status,
                startsAt,
                endsAt,
                localDate,
                idempotencyKey,
                normalize(request.patientEmail())
        );
        if (idempotencyKey != null) {
            appointment.recordCreateRequestSha256(AppointmentCreateFingerprint.of(request, verifiedSource));
        }
        var saved = appointmentRepository.saveAndFlush(appointment);
        if (saved.getStatus() == AppointmentStatus.CONFIRMED) {
            publishEmail(saved, AppointmentEmailEvent.Type.CONFIRMED);
        }
        return mapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public AppointmentResponse getAppointment(Long id) {
        return appointmentRepository.findByIdWithRelations(id)
                .map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getAppointments(Long doctorId, java.time.OffsetDateTime from, java.time.OffsetDateTime to, AppointmentStatus status) {
        if (!to.isAfter(from))
            throw new BusinessValidationException("Query to must be after from.");

        return findAppointments(doctorId, from, to, status).stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public AppointmentResponse updateStatus(Long id, AppointmentStatus status) {
        var appointment = appointmentRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found: " + id));
        var previousStatus = appointment.getStatus();
        validateStatusTransition(previousStatus, status);
        if (previousStatus == status) return mapper.toResponse(appointment);
        appointment.updateStatus(status);
        if (status == AppointmentStatus.CONFIRMED) {
            publishEmail(appointment, AppointmentEmailEvent.Type.CONFIRMED);
        } else if (status == AppointmentStatus.CANCELLED) {
            publishEmail(appointment, AppointmentEmailEvent.Type.CANCELLED);
        }
        return mapper.toResponse(appointment);
    }

    @Transactional
    public AppointmentResponse updateDetails(Long id, AppointmentDetailsUpdateRequest request) {
        var appointment = appointmentRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found: " + id));
        var patientName = normalize(request.patientName());
        var patientPhone = normalize(request.patientPhone());
        var patientEmail = normalize(request.patientEmail());
        var reason = normalize(request.reason());
        if (Objects.equals(appointment.getPatientName(), patientName)
                && Objects.equals(appointment.getPatientPhone(), patientPhone)
                && Objects.equals(appointment.getPatientEmail(), patientEmail)
                && Objects.equals(appointment.getReason(), reason))
            return mapper.toResponse(appointment);

        var emailChanged = !Objects.equals(appointment.getPatientEmail(), patientEmail);
        appointment.updateDetails(patientName, patientPhone, patientEmail, reason);
        var saved = appointmentRepository.saveAndFlush(appointment);
        if (emailChanged && saved.getStatus() == AppointmentStatus.CONFIRMED && patientEmail != null) {
            publishEmail(saved, AppointmentEmailEvent.Type.CONFIRMED);
        }
        return mapper.toResponse(saved);
    }

    private void publishEmail(Appointment appointment, AppointmentEmailEvent.Type type) {
        if (appointment.getPatientEmail() == null) return;
        eventPublisher.publishEvent(new AppointmentEmailEvent(
                type,
                appointment.getPatientEmail(),
                appointment.getPatientName(),
                appointment.getDoctor().getFullName(),
                appointment.getStartsAt(),
                appointment.getDoctor().getTimeZone(),
                appointment.getId(),
                appointment.getDoctor().getId()
        ));
    }

    private Optional<Appointment> findExistingIdempotentAppointment(AppointmentCreateRequest request, String idempotencyKey,
                                                                    AppointmentSource verifiedSource) {
        var existing = appointmentRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isEmpty()) return Optional.empty();
        var doctor = doctorRepository.findById(request.doctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found: " + request.doctorId()));
        var duration = request.durationMinutes() == null ? doctor.getDefaultAppointmentMinutes() : request.durationMinutes();
        SchedulingValidation.validateDuration(duration);
        validateIdempotentReplay(existing.get(), request, doctor, duration, verifiedSource);
        return existing;
    }

    private void validateIdempotentReplay(Appointment existing, AppointmentCreateRequest request, Doctor doctor,
                                          Integer duration, AppointmentSource verifiedSource) {
        if (existing.getCreateRequestSha256() != null) {
            if (!existing.getCreateRequestSha256().equals(AppointmentCreateFingerprint.of(request, verifiedSource))) {
                throw new ResourceAlreadyExistsException("Idempotency key already used with different appointment payload.");
            }
            return;
        }

        var status = request.status() == null ? AppointmentStatus.CONFIRMED : request.status();
        var expectedEndsAt = request.startsAt().plusMinutes(duration);
        var expectedLocalDate = request.startsAt().atZoneSameInstant(ZoneId.of(doctor.getTimeZone())).toLocalDate();
        var existingCallId = existing.getCall() == null ? null : existing.getCall().getId();

        if (!Objects.equals(existing.getDoctor().getId(), doctor.getId())
                || !Objects.equals(existing.getStartsAt(), request.startsAt())
                || !Objects.equals(existing.getEndsAt(), expectedEndsAt)
                || !Objects.equals(existing.getLocalDate(), expectedLocalDate)
                || !Objects.equals(existing.getPatientName(), normalize(request.patientName()))
                || !Objects.equals(existing.getPatientPhone(), normalize(request.patientPhone()))
                || !Objects.equals(existing.getPatientEmail(), normalize(request.patientEmail()))
                || !Objects.equals(existing.getReason(), normalize(request.reason()))
                || !Objects.equals(existingCallId, request.callId())
                || existing.getSource() != verifiedSource
                || existing.getStatus() != status) {
            throw new ResourceAlreadyExistsException("Idempotency key already used with different appointment payload.");
        }
    }

    private Doctor getDoctorForUpdate(Long doctorId) {
        return doctorRepository.findByIdForUpdate(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found: " + doctorId));
    }

    private Call getCall(Long callId) {
        return callRepository.findById(callId)
                .orElseThrow(() -> new ResourceNotFoundException("Call not found: " + callId));
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    private List<Appointment> findAppointments(Long doctorId, java.time.OffsetDateTime from, java.time.OffsetDateTime to, AppointmentStatus status) {
        if (doctorId != null && status != null) {
            return appointmentRepository.findForDoctorAndStatus(doctorId, status, from, to);
        }
        if (doctorId != null) {
            return appointmentRepository.findForDoctor(doctorId, from, to);
        }
        if (status != null) {
            return appointmentRepository.findForStatus(status, from, to);
        }
        return appointmentRepository.findForRange(from, to);
    }

    private void validateStatusTransition(AppointmentStatus current, AppointmentStatus requested) {
        if (current == requested) return;
        var allowed = switch (current) {
            case PENDING -> List.of(AppointmentStatus.CONFIRMED, AppointmentStatus.CANCELLED);
            case CONFIRMED -> List.of(AppointmentStatus.CANCELLED, AppointmentStatus.COMPLETED, AppointmentStatus.NO_SHOW);
            case CANCELLED, COMPLETED, NO_SHOW -> List.<AppointmentStatus>of();
        };
        if (!allowed.contains(requested))
            throw new BusinessValidationException("Appointment status transition from " + current + " to " + requested + " is not allowed.");
    }
}
