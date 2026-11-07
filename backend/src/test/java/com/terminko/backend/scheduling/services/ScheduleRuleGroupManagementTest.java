package com.terminko.backend.scheduling.services;

import com.terminko.backend.PostgresTestConfiguration;
import org.springframework.context.annotation.Import;
import com.terminko.backend.doctors.Doctor;
import com.terminko.backend.doctors.DoctorRepository;
import com.terminko.backend.scheduling.dtos.ScheduleRuleGroupRequest;
import com.terminko.backend.scheduling.entity.DoctorScheduleRule;
import com.terminko.backend.scheduling.entity.DoctorScheduleRuleGroup;
import com.terminko.backend.scheduling.entity.ScheduleRecurrenceType;
import com.terminko.backend.scheduling.repos.DoctorScheduleRuleRepository;
import com.terminko.backend.scheduling.repos.DoctorSchedulingRuleGroupRepository;
import com.terminko.backend.shared.exception.BusinessValidationException;
import com.terminko.backend.shared.exception.ResourceAlreadyExistsException;
import com.terminko.backend.shared.exception.ResourceNotFoundException;
import com.terminko.backend.specializations.SpecializationRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@Import(PostgresTestConfiguration.class)
@SpringBootTest
@Transactional
class ScheduleRuleGroupManagementTest {
    @Autowired private ScheduleRuleService service;
    @Autowired private DoctorRepository doctorRepository;
    @Autowired private SpecializationRepository specializationRepository;
    @Autowired private DoctorSchedulingRuleGroupRepository groupRepository;
    @Autowired private DoctorScheduleRuleRepository ruleRepository;
    @Autowired private EntityManager entityManager;

    @Test
    void createsAndRenamesGroupsWithUniqueNamesPerDoctor() {
        var doctor = createDoctor();
        var anotherDoctor = createDoctor();
        var first = service.createGroup(doctor.getId(), new ScheduleRuleGroupRequest("  Weekdays  "));
        var second = service.createGroup(doctor.getId(), new ScheduleRuleGroupRequest("Weekend"));

        assertEquals("Weekdays", first.name());
        assertEquals("Weekend", second.name());
        assertThrows(ResourceAlreadyExistsException.class, () -> service.createGroup(
                doctor.getId(), new ScheduleRuleGroupRequest(" weekdays ")));

        var renamed = service.updateGroup(doctor.getId(), first.id(), new ScheduleRuleGroupRequest("  Clinic hours  "));
        assertEquals("Clinic hours", renamed.name());
        assertEquals("Clinic hours", groupRepository.findById(first.id()).orElseThrow().getName());
        assertThrows(ResourceAlreadyExistsException.class, () -> service.updateGroup(
                doctor.getId(), first.id(), new ScheduleRuleGroupRequest(" weekend ")));
        assertThrows(ResourceNotFoundException.class, () -> service.updateGroup(
                anotherDoctor.getId(), first.id(), new ScheduleRuleGroupRequest("Other")));
    }

    @Test
    void deletingGroupLeavesItsRulesActiveAndUngrouped() {
        var doctor = createDoctor();
        var group = service.createGroup(doctor.getId(), new ScheduleRuleGroupRequest("Morning"));
        var groupEntity = groupRepository.findById(group.id()).orElseThrow();
        var date = LocalDate.now().plusDays(1);
        var rule = new DoctorScheduleRule(
                doctor, groupEntity, "Morning shift", ScheduleRecurrenceType.DATES,
                date, null, null, LocalTime.of(9, 0), LocalTime.of(12, 0), false
        );
        rule.replaceDates(List.of(date));
        rule = ruleRepository.saveAndFlush(rule);
        var ruleId = rule.getId();

        service.deleteGroup(doctor.getId(), group.id());
        entityManager.clear();

        assertTrue(groupRepository.findById(group.id()).isEmpty());
        var survivingRule = ruleRepository.findByIdAndDoctorId(ruleId, doctor.getId()).orElseThrow();
        assertNull(survivingRule.getGroup());
        assertTrue(survivingRule.isActive());
        assertEquals("Morning shift", survivingRule.getName());
        assertThrows(ResourceNotFoundException.class, () -> service.deleteGroup(doctor.getId(), group.id()));
    }

    @Test
    void rejectsBlankAndTooLongNames() {
        var doctor = createDoctor();
        assertThrows(BusinessValidationException.class, () -> service.createGroup(
                doctor.getId(), new ScheduleRuleGroupRequest("  ")));
        assertThrows(BusinessValidationException.class, () -> service.createGroup(
                doctor.getId(), new ScheduleRuleGroupRequest("x".repeat(201))));
    }

    @Test
    void preExistingDuplicateNamesReportConflictInsteadOfSingleResultFailure() {
        var doctor = createDoctor();
        var first = groupRepository.saveAndFlush(new DoctorScheduleRuleGroup(doctor, "Weekdays"));
        groupRepository.saveAndFlush(new DoctorScheduleRuleGroup(doctor, "weekdays"));
        groupRepository.saveAndFlush(new DoctorScheduleRuleGroup(doctor, "WEEKDAYS"));

        assertThrows(ResourceAlreadyExistsException.class, () -> service.createGroup(
                doctor.getId(), new ScheduleRuleGroupRequest(" Weekdays ")));
        assertThrows(ResourceAlreadyExistsException.class, () -> service.updateGroup(
                doctor.getId(), first.getId(), new ScheduleRuleGroupRequest("Weekdays")));

        var renamed = service.updateGroup(doctor.getId(), first.getId(),
                new ScheduleRuleGroupRequest("Morning"));
        assertEquals("Morning", renamed.name());
    }

    private Doctor createDoctor() {
        var specialization = specializationRepository.findAll().getFirst();
        return doctorRepository.saveAndFlush(new Doctor(
                "Dr. Group Test", "Zagreb", null, null,
                Set.of(specialization), 30, "Europe/Zagreb"
        ));
    }
}
