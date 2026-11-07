package com.terminko.backend.dev;

import com.terminko.backend.calls.entity.Call;
import com.terminko.backend.calls.entity.CallMessage;
import com.terminko.backend.calls.entity.CallMessageSpeaker;
import com.terminko.backend.calls.repos.CallMessageRepository;
import com.terminko.backend.calls.repos.CallRepository;
import com.terminko.backend.calls.services.CallStatisticsService;
import com.terminko.backend.doctors.Doctor;
import com.terminko.backend.doctors.DoctorRepository;
import com.terminko.backend.scheduling.entity.*;
import com.terminko.backend.scheduling.repos.AppointmentRepository;
import com.terminko.backend.scheduling.repos.DoctorScheduleOverrideRepository;
import com.terminko.backend.scheduling.repos.DoctorScheduleRuleRepository;
import com.terminko.backend.scheduling.repos.DoctorSchedulingRuleGroupRepository;
import com.terminko.backend.scheduling.services.AvailabilityGenerationService;
import com.terminko.backend.shared.DateTimeExtensions;
import com.terminko.backend.specializations.Specialization;
import com.terminko.backend.specializations.SpecializationRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.LinkedHashSet;
import java.util.List;

@Component
@Profile("dev")
public class DevDataSeeder implements ApplicationRunner {
    private final SpecializationRepository specializationRepository;
    private final DoctorRepository doctorRepository;
    private final DoctorSchedulingRuleGroupRepository ruleGroupRepository;
    private final DoctorScheduleRuleRepository ruleRepository;
    private final DoctorScheduleOverrideRepository overrideRepository;
    private final AppointmentRepository appointmentRepository;
    private final AvailabilityGenerationService availabilityGenerationService;
    private final CallRepository callRepository;
    private final CallMessageRepository callMessageRepository;
    private final CallStatisticsService callStatisticsService;

    public DevDataSeeder(
            SpecializationRepository specializationRepository,
            DoctorRepository doctorRepository,
            DoctorSchedulingRuleGroupRepository ruleGroupRepository,
            DoctorScheduleRuleRepository ruleRepository,
            DoctorScheduleOverrideRepository overrideRepository,
            AppointmentRepository appointmentRepository,
            AvailabilityGenerationService availabilityGenerationService,
            CallRepository callRepository,
            CallMessageRepository callMessageRepository,
            CallStatisticsService callStatisticsService
    ) {
        this.specializationRepository = specializationRepository;
        this.doctorRepository = doctorRepository;
        this.ruleGroupRepository = ruleGroupRepository;
        this.ruleRepository = ruleRepository;
        this.overrideRepository = overrideRepository;
        this.appointmentRepository = appointmentRepository;
        this.availabilityGenerationService = availabilityGenerationService;
        this.callRepository = callRepository;
        this.callMessageRepository = callMessageRepository;
        this.callStatisticsService = callStatisticsService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        var cardiology = ensureSpecialization("Kardiologija", "Dijagnostika i lijecenje bolesti srca i krvnih zila.");
        var dermatology = ensureSpecialization("Dermatologija", "Pregledi koze, madeza, kose i noktiju.");
        var neurology = ensureSpecialization("Neurologija", "Dijagnostika i lijecenje poremecaja zivcanog sustava.");
        var pediatrics = ensureSpecialization("Pedijatrija", "Zdravstvena skrb za djecu i adolescente.");
        var orthopedics = ensureSpecialization("Ortopedija", "Pregledi kostiju, zglobova, misica i sportskih ozljeda.");
        var internalMedicine = ensureSpecialization("Interna medicina", "Pregledi i pracenje opceg internistickog zdravlja.");
        var allergy = ensureSpecialization("Alergologija", "Dijagnostika i lijecenje alergijskih bolesti.");

        var ana = ensureDoctor(
                "Dr. Ana Horvat",
                "Ulica grada Vukovara 12, Zagreb",
                "ana.horvat@terminko.test",
                "+385 91 100 1001",
                30,
                "Europe/Zagreb",
                cardiology,
                internalMedicine
        );
        var marko = ensureDoctor(
                "Dr. Marko Kovac",
                "Radnicka cesta 45, Zagreb",
                "marko.kovac@terminko.test",
                "+385 91 100 1002",
                20,
                "Europe/Zagreb",
                pediatrics,
                allergy
        );
        var petra = ensureDoctor(
                "Dr. Petra Babic",
                "Riva 8, Split",
                "petra.babic@terminko.test",
                "+385 91 100 1003",
                30,
                "Europe/Zagreb",
                dermatology
        );
        var ivan = ensureDoctor(
                "Dr. Ivan Novak",
                "Korzo 21, Rijeka",
                "ivan.novak@terminko.test",
                "+385 91 100 1004",
                45,
                "Europe/Zagreb",
                neurology,
                orthopedics
        );

        var today = LocalDate.now(DateTimeExtensions.DEFAULT_ZONE);
        var monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        var horizonEnd = today.plusMonths(3);

        seedSchedules(ana, monday, horizonEnd, List.of(
                new WeeklyRuleSeed("Clinic mornings", "Clinic hours", "FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR", "09:00", "13:00"),
                new WeeklyRuleSeed("Clinic afternoons", "Clinic hours", "FREQ=WEEKLY;BYDAY=MO,TU,WE,TH", "14:00", "17:00")
        ));
        seedDatesRule(ana, "Saturday urgent clinic", "On-call", today.plusDays(12), "10:00", "12:00", today.plusDays(12));

        seedSchedules(marko, monday, horizonEnd, List.of(
                new WeeklyRuleSeed("Pediatric clinic", "Clinic hours", "FREQ=WEEKLY;BYDAY=MO,WE,FR", "10:00", "16:00"),
                new WeeklyRuleSeed("Allergy consultations", "Procedure block", "FREQ=WEEKLY;BYDAY=TU,TH", "12:00", "18:00")
        ));

        seedSchedules(petra, monday, horizonEnd, List.of(
                new WeeklyRuleSeed("Dermatology mornings", "Clinic hours", "FREQ=WEEKLY;BYDAY=TU,TH", "08:00", "12:00"),
                new WeeklyRuleSeed("Procedure block", "Procedure block", "FREQ=WEEKLY;BYDAY=FR", "13:00", "17:00")
        ));

        seedSchedules(ivan, monday, horizonEnd, List.of(
                new WeeklyRuleSeed("Neurology clinic", "Clinic hours", "FREQ=WEEKLY;BYDAY=MO,TU,WE,TH", "09:00", "15:00"),
                new WeeklyRuleSeed("Late MRI reviews", "On-call", "FREQ=WEEKLY;BYDAY=WE", "18:00", "21:00")
        ));

        seedOverride(ana, today.plusDays(5), ScheduleOverrideMode.CLOSED, "Conference day", List.of());
        seedOverride(ana, today.plusDays(3), ScheduleOverrideMode.ADD, "Early follow-up block", List.of(new WindowSeed("08:00", "09:00", false)));
        seedOverride(marko, today.plusDays(2), ScheduleOverrideMode.REPLACE, "School screening clinic", List.of(new WindowSeed("12:00", "18:00", false)));
        seedOverride(petra, today.plusDays(7), ScheduleOverrideMode.CLOSED, "Annual leave", List.of());

        List.of(ana, marko, petra, ivan).forEach(doctor -> availabilityGenerationService.regenerateDefaultHorizon(doctor.getId()));

        var callOne = seedCompletedCall(
                "dev-conversation-001",
                "+385 91 222 3333",
                246,
                "Patient booked a cardiology control appointment.",
                "Appointment confirmed"
        );
        var callTwo = seedCompletedCall(
                "dev-conversation-002",
                "+385 91 444 5555",
                188,
                "Parent asked for pediatric allergy availability.",
                "Follow-up scheduled"
        );
        var callThree = seedInProgressCall("dev-conversation-003", "+385 91 666 7777");

        seedMessages(callOne, List.of(
                new MessageSeed(CallMessageSpeaker.AGENT, "Hello, this is Terminko. How can I help today?"),
                new MessageSeed(CallMessageSpeaker.CALLER, "I need a cardiology checkup sometime this week."),
                new MessageSeed(CallMessageSpeaker.AGENT, "Dr. Ana Horvat has a free appointment tomorrow morning."),
                new MessageSeed(CallMessageSpeaker.CALLER, "That works for me. Please book it.")
        ));
        seedMessages(callTwo, List.of(
                new MessageSeed(CallMessageSpeaker.AGENT, "Thank you for calling Terminko."),
                new MessageSeed(CallMessageSpeaker.CALLER, "My child needs an allergy consultation."),
                new MessageSeed(CallMessageSpeaker.AGENT, "Dr. Marko Kovac is available later this week.")
        ));
        seedMessages(callThree, List.of(
                new MessageSeed(CallMessageSpeaker.AGENT, "Terminko support, how can I help?"),
                new MessageSeed(CallMessageSpeaker.CALLER, "I am checking available neurology appointments.")
        ));

        seedAppointment(ana, callOne, "dev-appointment-ana-confirmed", "Ivan Ilic", "+385 91 222 3333", "Cardiology control", AppointmentSource.AI_CALL, AppointmentStatus.CONFIRMED, today.plusDays(1), "09:30");
        seedAppointment(ana, null, "dev-appointment-ana-pending", "Maja Maric", "+385 91 333 4444", "Follow-up consultation", AppointmentSource.ADMIN, AppointmentStatus.PENDING, today.plusDays(1), "10:30");
        seedAppointment(marko, callTwo, "dev-appointment-marko-confirmed", "Luka Kralj", "+385 91 444 5555", "Allergy consultation", AppointmentSource.AI_CALL, AppointmentStatus.CONFIRMED, today.plusDays(2), "12:20");
        seedAppointment(petra, null, "dev-appointment-petra-completed", "Nika Vidovic", "+385 91 555 6666", "Dermatology check", AppointmentSource.ADMIN, AppointmentStatus.COMPLETED, today.minusDays(1), "08:30");
        seedAppointment(ivan, null, "dev-appointment-ivan-cancelled", "Tomislav Juric", "+385 91 777 8888", "Neurology review", AppointmentSource.ADMIN, AppointmentStatus.CANCELLED, today.plusDays(4), "09:00");
    }

    private Specialization ensureSpecialization(String name, String description) {
        return specializationRepository.findByName(name)
                .orElseGet(() -> specializationRepository.save(new Specialization(name, description)));
    }

    private Doctor ensureDoctor(
            String fullName,
            String address,
            String email,
            String phoneNumber,
            Integer defaultAppointmentMinutes,
            String timeZone,
            Specialization... specializations
    ) {
        return doctorRepository.findByEmail(email)
                .orElseGet(() -> doctorRepository.save(new Doctor(
                        fullName,
                        address,
                        email,
                        phoneNumber,
                        new LinkedHashSet<>(List.of(specializations)),
                        defaultAppointmentMinutes,
                        timeZone
                )));
    }

    private void seedSchedules(Doctor doctor, LocalDate startDate, LocalDate untilDate, List<WeeklyRuleSeed> rules) {
        rules.forEach(rule -> {
            var group = ensureRuleGroup(doctor, rule.groupName());
            ensureRule(
                    doctor,
                    group,
                    rule.name(),
                    ScheduleRecurrenceType.RRULE,
                    startDate,
                    untilDate,
                    rule.rrule(),
                    List.of(),
                    LocalTime.parse(rule.startTime()),
                    LocalTime.parse(rule.endTime()),
                    false
            );
        });
    }

    private void seedDatesRule(Doctor doctor, String name, String groupName, LocalDate dtstartDate, String startTime, String endTime, LocalDate... dates) {
        var group = ensureRuleGroup(doctor, groupName);
        ensureRule(
                doctor,
                group,
                name,
                ScheduleRecurrenceType.DATES,
                dtstartDate,
                null,
                null,
                List.of(dates),
                LocalTime.parse(startTime),
                LocalTime.parse(endTime),
                false
        );
    }

    private DoctorScheduleRuleGroup ensureRuleGroup(Doctor doctor, String name) {
        return ruleGroupRepository.findFirstByDoctorIdAndNameOrderByIdAsc(doctor.getId(), name)
                .orElseGet(() -> ruleGroupRepository.save(new DoctorScheduleRuleGroup(doctor, name)));
    }

    private void ensureRule(
            Doctor doctor,
            DoctorScheduleRuleGroup group,
            String name,
            ScheduleRecurrenceType recurrenceType,
            LocalDate dtstartDate,
            LocalDate untilDate,
            String rrule,
            List<LocalDate> dates,
            LocalTime startTime,
            LocalTime endTime,
            boolean endsNextDay
    ) {
        if (ruleRepository.findByDoctorIdAndNameAndActiveTrue(doctor.getId(), name).isPresent()) {
            return;
        }

        var rule = new DoctorScheduleRule(doctor, group, name, recurrenceType, dtstartDate, untilDate, rrule, startTime, endTime, endsNextDay);
        rule.replaceDates(dates);
        ruleRepository.save(rule);
    }

    private void seedOverride(Doctor doctor, LocalDate date, ScheduleOverrideMode mode, String reason, List<WindowSeed> windows) {
        if (overrideRepository.findByDoctorIdAndLocalDate(doctor.getId(), date).isPresent()) {
            return;
        }

        var override = new DoctorScheduleOverride(doctor, date, mode, reason);
        override.replaceWindows(windows.stream()
                .map(window -> new DoctorScheduleOverrideWindow(LocalTime.parse(window.startTime()), LocalTime.parse(window.endTime()), window.endsNextDay()))
                .toList());
        overrideRepository.save(override);
    }

    private Call seedCompletedCall(String conversationId, String callerPhone, int durationSeconds, String summary, String outcome) {
        var existing = callRepository.findByElevenLabsConversationId(conversationId);
        if (existing.isPresent()) {
            return existing.get();
        }

        var call = new Call(conversationId, callerPhone);
        call.complete(call.getStartedAt().plusSeconds(durationSeconds), durationSeconds, summary, outcome);
        var saved = callRepository.save(call);
        callStatisticsService.recordCompletedCall(durationSeconds);
        return saved;
    }

    private Call seedInProgressCall(String conversationId, String callerPhone) {
        return callRepository.findByElevenLabsConversationId(conversationId)
                .orElseGet(() -> callRepository.save(new Call(conversationId, callerPhone)));
    }

    private void seedMessages(Call call, List<MessageSeed> messages) {
        var startedAt = call.getStartedAt() == null ? OffsetDateTime.now(DateTimeExtensions.DEFAULT_ZONE) : call.getStartedAt();

        for (int index = 0; index < messages.size(); index++) {
            var sequenceNo = index + 1;
            if (callMessageRepository.existsByCallIdAndSequenceNo(call.getId(), sequenceNo)) {
                continue;
            }

            var message = messages.get(index);
            callMessageRepository.save(new CallMessage(
                    call,
                    sequenceNo,
                    message.speaker(),
                    message.text(),
                    startedAt.plusSeconds(index * 18L)
            ));
        }
    }

    private void seedAppointment(
            Doctor doctor,
            Call call,
            String idempotencyKey,
            String patientName,
            String patientPhone,
            String reason,
            AppointmentSource source,
            AppointmentStatus status,
            LocalDate localDate,
            String startTime
    ) {
        if (appointmentRepository.findByIdempotencyKey(idempotencyKey).isPresent()) {
            return;
        }

        var startsAt = atDoctorTime(doctor, localDate, LocalTime.parse(startTime));
        var endsAt = startsAt.plusMinutes(doctor.getDefaultAppointmentMinutes());
        appointmentRepository.save(new Appointment(
                doctor,
                call,
                patientName,
                patientPhone,
                reason,
                source,
                status,
                startsAt,
                endsAt,
                localDate,
                idempotencyKey
        ));
    }

    private OffsetDateTime atDoctorTime(Doctor doctor, LocalDate localDate, LocalTime localTime) {
        return localDate.atTime(localTime)
                .atZone(ZoneId.of(doctor.getTimeZone()))
                .toOffsetDateTime();
    }

    private record WeeklyRuleSeed(String name, String groupName, String rrule, String startTime, String endTime) {
    }

    private record WindowSeed(String startTime, String endTime, boolean endsNextDay) {
    }

    private record MessageSeed(CallMessageSpeaker speaker, String text) {
    }
}
