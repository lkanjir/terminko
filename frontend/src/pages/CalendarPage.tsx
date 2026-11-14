import { useMemo, useRef, useState, type ChangeEvent, type FormEvent } from "react";
import { isAxiosError } from "axios";
import { apiErrorMessage } from "../services/apiError";
import FullCalendar from "@fullcalendar/react";
import dayGridPlugin from "@fullcalendar/daygrid";
import timeGridPlugin from "@fullcalendar/timegrid";
import interactionPlugin from "@fullcalendar/interaction";
import rrulePlugin from "@fullcalendar/rrule";
import luxonPlugin from "@fullcalendar/luxon3";
import type { DateSelectArg, DatesSetArg, EventClickArg } from "@fullcalendar/core";
import { DateTime } from "luxon";
import { useSearchParams } from "react-router-dom";
import { useAuth } from "../auth/useAuth";
import { AddIcon, CalendarIcon, TrashIcon } from "../components/icons";
import { useDoctors } from "../hooks/useDoctors";
import { useAvailability } from "../hooks/scheduling/useAvailability";
import { DoctorDeactivationAppointments } from "../features/calendar/DoctorDeactivationAppointments";
import { useAppointment, useAppointments, useCreateAppointment, useUpdateAppointmentStatus } from "../hooks/scheduling/useAppointments";
import { AppointmentDetailsEditor } from "../features/calendar/AppointmentDetailsEditor";
import { AppointmentEmailHistory } from "../features/calendar/AppointmentEmailHistory";
import { AppointmentRescheduleForm } from "../features/calendar/AppointmentRescheduleForm";
import {
  useCreateRule,
  useCreateRuleGroup,
  useDeleteRule,
  useDeleteRuleGroup,
  useRuleGroups,
  useRules,
  useUpdateRule,
  useUpdateRuleGroup,
} from "../hooks/scheduling/useScheduleRules";
import { useDeleteOverride, useOverrides, useUpdateOverride, useUpdateOverrideRange } from "../hooks/scheduling/useScheduleOverrides";
import type { Doctor } from "../types/doctor";
import type { Appointment, AppointmentStatus } from "../types/scheduling/appointment";
import type { DoctorScheduleRule } from "../types/scheduling/doctorScheduleRule";
import type { ScheduleOverride, ScheduleOverrideMode } from "../types/scheduling/scheduleOverride";
import type { TimeWindow } from "../types/scheduling/timeWindow";
import {
  emptyRuleFormValues,
  buildRulePayload,
  resolveRuleDates,
  WEEKDAY_OPTIONS,
  weekdayForDate,
  type RuleFormValues,
  type WeekdayCode,
} from "../features/calendar/calendarForms";
import {
  mapAppointmentsToEvents,
  mapAvailabilityToEvents,
  mapDraftAppointmentToEvents,
  mapDraftRuleToEvents,
  mapOverridesToEvents,
  mapRulesToEvents,
  toVisibleRange,
} from "../features/calendar/calendarMappers";
import {
  appointmentStatusActions,
  appointmentStartOptions,
  buildAppointmentPayload,
  createAppointmentIdempotencyKey,
  durationFromSelection,
  emptyAppointmentFormValues,
  statusLabel,
  validateAppointmentForm,
  type AppointmentFormValues,
} from "../features/calendar/appointmentForms";

const DEFAULT_ZONE = "Europe/Zagreb";

type VisibleRange = ReturnType<typeof toVisibleRange> & {
  viewType: string;
};

type CalendarPosition = {
  date: string;
  view: string;
};

type InspectorTab = "rule" | "override" | "appointment";

type OverrideFormValues = {
  applyRange: boolean;
  localDate: string;
  fromDate: string;
  toDate: string;
  mode: ScheduleOverrideMode;
  reason: string;
  windows: TimeWindow[];
};

function todayInZone(zone: string) {
  return DateTime.now().setZone(zone).toISODate() ?? DateTime.now().toFormat("yyyy-MM-dd");
}

function timeInputValue(value: string) {
  return value.slice(0, 5);
}

function defaultOverrideForm(date: string): OverrideFormValues {
  return {
    applyRange: false,
    localDate: date,
    fromDate: date,
    toDate: date,
    mode: "CLOSED",
    reason: "",
    windows: [{ startTime: "09:00", endTime: "17:00", endsNextDay: false }],
  };
}

function selectedDoctor(doctors: Doctor[] | undefined, doctorId: number | null) {
  return doctors?.find((doctor) => doctor.id === doctorId) ?? null;
}

export default function CalendarPage() {
  const [searchParams] = useSearchParams();
  const requestedDoctorId = Number(searchParams.get("doctorId"));
  const doctorsQuery = useDoctors();
  const doctors = useMemo(() => doctorsQuery.data ?? [], [doctorsQuery.data]);
  const doctor = selectedDoctor(doctors, requestedDoctorId) ?? doctors.find((item) => item.isActive) ?? doctors[0] ?? null;
  const [calendarPosition, setCalendarPosition] = useState<CalendarPosition | null>(null);
  if (doctorsQuery.isPending) return <p role="status">Loading doctors…</p>;
  if (doctorsQuery.isError) return <div role="alert">Could not load doctors. <button type="button" onClick={() => void doctorsQuery.refetch()} className="underline">Try again</button></div>;

  return (
    <DoctorCalendar
      key={doctor?.id}
      doctor={doctor}
      doctors={doctors}
      calendarPosition={calendarPosition}
      onCalendarPositionChange={setCalendarPosition}
    />
  );
}

type DoctorCalendarProps = {
  doctor: Doctor | null;
  doctors: Doctor[];
  calendarPosition: CalendarPosition | null;
  onCalendarPositionChange: (position: CalendarPosition) => void;
};

function DoctorCalendar({ doctor, doctors, calendarPosition, onCalendarPositionChange }: DoctorCalendarProps) {
  const { isAdmin } = useAuth();
  const [searchParams, setSearchParams] = useSearchParams();
  const requestedDoctorId = Number(searchParams.get("doctorId"));
  const activeDoctorId = doctor?.id ?? null;
  const canBook = doctor?.isActive === true;
  const reviewBookings = isAdmin && doctor != null && doctor.id === requestedDoctorId && searchParams.get("reviewBookings") === "true";
  const doctorZone = doctor?.timeZone ?? DEFAULT_ZONE;
  const currentDate = todayInZone(doctorZone);
  const requestedAppointmentId = Number(searchParams.get("appointmentId"));
  const requestedDate = searchParams.get("date") ?? "";
  const initialAppointmentId = requestedDoctorId === activeDoctorId && Number.isSafeInteger(requestedAppointmentId) && requestedAppointmentId > 0
    ? requestedAppointmentId
    : null;
  const calendarRef = useRef<FullCalendar>(null);
  const inspectorRef = useRef<HTMLDivElement>(null);
  const [initialPosition] = useState(() => {
    const date = DateTime.fromISO(requestedDate, { zone: doctorZone });
    return initialAppointmentId != null && date.isValid
      ? { date: date.toISODate()!, view: calendarPosition?.view ?? "timeGridWeek" }
      : calendarPosition;
  });

  const [visibleRange, setVisibleRange] = useState<VisibleRange | null>(null);
  const [selectedInspectorTab, setInspectorTab] = useState<InspectorTab | null>(null);
  const inspectorTab = isAdmin ? selectedInspectorTab ?? (reviewBookings || initialAppointmentId != null ? "appointment" : "rule") : "appointment";
  const [showRules, setShowRules] = useState(true);
  const [showOverrides, setShowOverrides] = useState(true);
  const [showAppointments, setShowAppointments] = useState(true);
  const [showAvailability, setShowAvailability] = useState(true);
  const [ruleForm, setRuleForm] = useState<RuleFormValues>(() => emptyRuleFormValues(currentDate, doctorZone));
  const [editingRuleId, setEditingRuleId] = useState<number | null>(null);
  const [draftRuleActive, setDraftRuleActive] = useState(false);
  const [newDateValue, setNewDateValue] = useState(currentDate);
  const [overrideForm, setOverrideForm] = useState<OverrideFormValues>(() => defaultOverrideForm(currentDate));
  const [selectedOverrideId, setSelectedOverrideId] = useState<number | null>(null);
  const [appointmentForm, setAppointmentForm] = useState<AppointmentFormValues>(() => emptyAppointmentFormValues(currentDate, doctor?.defaultAppointmentMinutes ?? 30));
  const [selectedAppointmentId, setSelectedAppointmentId] = useState<number | null>(initialAppointmentId);
  const [selectedAppointmentSnapshot, setSelectedAppointmentSnapshot] = useState<Appointment | null>(null);
  const [appointmentEditor, setAppointmentEditor] = useState<"details" | "reschedule" | null>(null);
  const [draftAppointmentActive, setDraftAppointmentActive] = useState(false);
  const [appointmentError, setAppointmentError] = useState<string | null>(null);
  const [newGroupName, setNewGroupName] = useState("");
  const [renameGroupName, setRenameGroupName] = useState<string | null>(null);
  const [ruleGroupError, setRuleGroupError] = useState<string | null>(null);
  const [scheduleError, setScheduleError] = useState<string | null>(null);

  const ruleGroupsQuery = useRuleGroups(activeDoctorId);
  const rulesQuery = useRules(activeDoctorId);
  const overridesQuery = useOverrides(activeDoctorId, visibleRange?.fromDate ?? null, visibleRange?.toDate ?? null);
  const appointmentsQuery = useAppointments({
    doctorId: activeDoctorId ?? undefined,
    from: visibleRange?.fromDateTime ?? null,
    to: visibleRange?.toDateTime ?? null,
    enabled: activeDoctorId != null,
  });
  const appointmentQuery = useAppointment(selectedAppointmentId);
  const availabilityQuery = useAvailability({
    doctorId: activeDoctorId ?? undefined,
    from: visibleRange?.fromDateTime ?? null,
    to: visibleRange?.toDateTime ?? null,
    durationMinutes: doctor?.defaultAppointmentMinutes,
    limit: 200,
    enabled: canBook && showAvailability && visibleRange?.viewType !== "dayGridMonth",
  });

  const createRule = useCreateRule(activeDoctorId ?? 0);
  const updateRule = useUpdateRule(activeDoctorId ?? 0);
  const deleteRule = useDeleteRule(activeDoctorId ?? 0);
  const createRuleGroup = useCreateRuleGroup(activeDoctorId ?? 0);
  const updateRuleGroup = useUpdateRuleGroup(activeDoctorId ?? 0);
  const deleteRuleGroup = useDeleteRuleGroup(activeDoctorId ?? 0);
  const updateOverride = useUpdateOverride(activeDoctorId ?? 0);
  const updateOverrideRange = useUpdateOverrideRange(activeDoctorId ?? 0);
  const deleteOverride = useDeleteOverride(activeDoctorId ?? 0);
  const createAppointment = useCreateAppointment();
  const updateAppointmentStatus = useUpdateAppointmentStatus();
  const ruleGroups = ruleGroupsQuery.data ?? [];
  const selectedRuleGroup = ruleGroups.find((group) => String(group.id) === ruleForm.groupId);
  const ruleGroupUnavailable = ruleForm.groupId !== "" && ruleGroupsQuery.isSuccess && !selectedRuleGroup;
  const ruleGroupPending = createRuleGroup.isPending || updateRuleGroup.isPending || deleteRuleGroup.isPending;
  const ruleWritePending = createRule.isPending || updateRule.isPending || deleteRule.isPending;

  const queriedAppointment = appointmentsQuery.data?.find((appointment) => appointment.id === selectedAppointmentId) ?? null;
  const appointmentMissing = isAxiosError(appointmentQuery.error) && appointmentQuery.error.response?.status === 404;
  const selectedAppointment = appointmentMissing ? null : appointmentQuery.data ?? queriedAppointment ?? (
    selectedAppointmentSnapshot?.id === selectedAppointmentId && selectedAppointmentSnapshot?.doctorId === activeDoctorId
      ? selectedAppointmentSnapshot
      : null
  );

  const isBooking = inspectorTab === "appointment";
  const scheduleEvents = [
    ...(showRules ? mapRulesToEvents(rulesQuery.data ?? []) : []),
    ...(showOverrides ? mapOverridesToEvents(overridesQuery.data ?? []) : []),
  ];
  const calendarEvents = [
    ...(isBooking && visibleRange?.viewType !== "dayGridMonth"
      ? scheduleEvents.map((event) => ({ ...event, display: "background" as const }))
      : scheduleEvents),
    ...(canBook && showAvailability ? mapAvailabilityToEvents(availabilityQuery.data ?? []) : []),
    ...(showAppointments ? mapAppointmentsToEvents(appointmentsQuery.data ?? []) : []),
    ...(draftRuleActive && inspectorTab === "rule" && editingRuleId == null ? mapDraftRuleToEvents(ruleForm) : []),
    ...(canBook && draftAppointmentActive && inspectorTab === "appointment" && selectedAppointmentId == null ? mapDraftAppointmentToEvents(appointmentForm, doctorZone) : []),
  ];

  const loadingCalendar =
    rulesQuery.isLoading ||
    overridesQuery.isLoading ||
    appointmentsQuery.isLoading ||
    (showAvailability && availabilityQuery.isLoading);

  function handleDoctorChange(event: ChangeEvent<HTMLSelectElement>) {
    const nextDoctorId = event.target.value;
    setSearchParams((previous) => {
      const next = new URLSearchParams(previous);
      next.delete("reviewBookings");
      next.delete("appointmentId");
      next.delete("date");
      next.set("doctorId", nextDoctorId);
      return next;
    }, { replace: true });
  }

  function handleDatesSet(arg: DatesSetArg) {
    const date = DateTime.fromJSDate(arg.view.calendar.getDate(), { zone: doctorZone }).toISODate();
    if (date && (date !== calendarPosition?.date || arg.view.type !== calendarPosition?.view)) {
      onCalendarPositionChange({ date, view: arg.view.type });
    }
    setVisibleRange({
      ...toVisibleRange(arg.start, arg.end, doctorZone),
      viewType: arg.view.type,
    });
  }

  function showAppointmentInspector() {
    setInspectorTab("appointment");

    if (!draftAppointmentActive && selectedAppointmentId == null) {
      setAppointmentForm((prev) => ({
        ...prev,
        durationMinutes: doctor?.defaultAppointmentMinutes ?? 30,
      }));
    }
  }

  function applySelection(arg: DateSelectArg) {
    if (inspectorTab === "appointment") {
      applyAppointmentSelection(arg);
      return;
    }

    if (ruleGroupPending || ruleWritePending) {
      return;
    }

    const start = DateTime.fromJSDate(arg.start).setZone(doctorZone);
    const end = DateTime.fromJSDate(arg.end).setZone(doctorZone);
    const localDate = start.toISODate() ?? currentDate;
    const endDate = end.toISODate() ?? localDate;
    const endsNextDay = endDate !== localDate && !arg.allDay;

    setInspectorTab("rule");
    setEditingRuleId(null);
    setRenameGroupName(null);
    setRuleGroupError(null);
    setDraftRuleActive(true);
    setSelectedOverrideId(null);
    setSelectedAppointmentId(null);
    setSelectedAppointmentSnapshot(null);
    setDraftAppointmentActive(false);
    setRuleForm((prev) => ({
      ...emptyRuleFormValues(localDate, doctorZone),
      name: prev.name,
      startTime: arg.allDay ? prev.startTime : start.toFormat("HH:mm"),
      endTime: arg.allDay ? prev.endTime : end.toFormat("HH:mm"),
      endsNextDay,
      dates: [localDate],
      weekdays: [weekdayForDate(localDate, doctorZone)],
    }));
    setNewDateValue(localDate);
    setOverrideForm(defaultOverrideForm(localDate));
  }

  function applyAppointmentSelection(arg: DateSelectArg) {
    if (!canBook) {
      return;
    }

    const start = DateTime.fromJSDate(arg.start).setZone(doctorZone);
    const end = DateTime.fromJSDate(arg.end).setZone(doctorZone);
    const localDate = start.toISODate() ?? currentDate;
    const durationMinutes = arg.allDay
      ? doctor?.defaultAppointmentMinutes ?? 30
      : durationFromSelection(start, end, doctor?.defaultAppointmentMinutes ?? 30);

    setSelectedAppointmentId(null);
    setSelectedAppointmentSnapshot(null);
    setSelectedOverrideId(null);
    setEditingRuleId(null);
    setDraftRuleActive(false);
    setDraftAppointmentActive(true);
    setAppointmentError(null);
    setAppointmentForm((prev) => ({
      ...prev,
      localDate,
      startTime: arg.allDay ? prev.startTime : start.toFormat("HH:mm"),
      durationMinutes,
      utcOffsetMinutes: start.offset,
      idempotencyKey: createAppointmentIdempotencyKey(),
    }));
  }

  function handleEventClick(arg: EventClickArg) {
    const kind = arg.event.extendedProps.kind as string | undefined;
    const sourceId = Number(arg.event.extendedProps.sourceId);

    if (kind === "rule" && isAdmin && !isBooking) {
      const rule = rulesQuery.data?.find((item) => item.id === sourceId);
      if (rule) {
        editRule(rule);
      }
      return;
    }

    if (kind === "override" && isAdmin && !isBooking) {
      const override = overridesQuery.data?.find((item) => item.id === sourceId);
      if (override) {
        editOverride(override);
      }
      return;
    }

    if (kind === "appointment") {
      const appointment = appointmentsQuery.data?.find((item) => item.id === sourceId);
      if (appointment) {
        editAppointment(appointment);
      }
    }
  }

  function editRule(rule: DoctorScheduleRule) {
    if (ruleGroupPending || ruleWritePending) {
      return;
    }

    const dates = rule.dates.length > 0 ? rule.dates : [rule.dtstartDate];
    const weekdays = parseWeeklyDays(rule.rrule) ?? [weekdayForDate(rule.dtstartDate, doctorZone)];
    setInspectorTab("rule");
    setEditingRuleId(rule.id);
    setRenameGroupName(null);
    setRuleGroupError(null);
    setDraftRuleActive(false);
    setSelectedAppointmentId(null);
    setSelectedAppointmentSnapshot(null);
    setDraftAppointmentActive(false);
    setAppointmentError(null);
    setRuleForm({
      name: rule.name,
      groupId: rule.groupId == null ? "" : String(rule.groupId),
      recurrenceType: rule.recurrenceType,
      dtstartDate: rule.dtstartDate,
      untilDate: rule.untilDate ?? "",
      weekdays,
      dates,
      startTime: timeInputValue(rule.startTime),
      endTime: timeInputValue(rule.endTime),
      endsNextDay: rule.endsNextDay,
    });
    setNewDateValue(dates[0]);
  }

  function editOverride(override: ScheduleOverride) {
    setInspectorTab("override");
    setSelectedOverrideId(override.id);
    setSelectedAppointmentId(null);
    setSelectedAppointmentSnapshot(null);
    setDraftAppointmentActive(false);
    setOverrideForm({
      applyRange: false,
      localDate: override.localDate,
      fromDate: override.localDate,
      toDate: override.localDate,
      mode: override.mode,
      reason: override.reason ?? "",
      windows: override.windows.length > 0 ? override.windows.map((window) => ({ ...window })) : [{ startTime: "09:00", endTime: "17:00", endsNextDay: false }],
    });
  }

  function editAppointment(appointment: Appointment) {
    setInspectorTab("appointment");
    setSelectedAppointmentId(appointment.id);
    setSelectedAppointmentSnapshot(appointment);
    setAppointmentEditor(null);
    setSelectedOverrideId(null);
    setEditingRuleId(null);
    setDraftRuleActive(false);
    setDraftAppointmentActive(false);
    setAppointmentForm(emptyAppointmentFormValues(currentDate, doctor?.defaultAppointmentMinutes ?? 30));
    setAppointmentError(null);
  }

  function handleAppointmentRescheduled(appointment: Appointment) {
    setAppointmentEditor(null);
    if (appointment.doctorId === activeDoctorId) {
      setShowAppointments(true);
      calendarRef.current?.getApi().gotoDate(appointment.startsAt);
      editAppointment(appointment);
    }

    setSearchParams((previous) => {
      const next = new URLSearchParams(previous);
      if (appointment.doctorId !== activeDoctorId) {
        next.delete("reviewBookings");
      }
      next.set("doctorId", String(appointment.doctorId));
      next.set("appointmentId", String(appointment.id));
      next.set("date", appointment.localDate);
      return next;
    }, { replace: true });
  }

  function updateRuleForm<K extends keyof RuleFormValues>(key: K, value: RuleFormValues[K]) {
    setRuleForm((prev) => ({ ...prev, [key]: value }));
  }

  function updateRuleRecurrenceType(recurrenceType: RuleFormValues["recurrenceType"]) {
    setRuleForm((prev) => {
      const hasDefaultDate = prev.dates.length === 1 && prev.dates[0] === prev.dtstartDate;

      return {
        ...prev,
        recurrenceType,
        dates: recurrenceType === "DATES" && hasDefaultDate ? [] : prev.dates,
        weekdays:
          recurrenceType === "RRULE" && prev.weekdays.length === 0
            ? [weekdayForDate(prev.dtstartDate, doctorZone)]
            : prev.weekdays,
      };
    });
  }

  function toggleWeekday(day: WeekdayCode) {
    setRuleForm((prev) => {
      const selected = prev.weekdays.includes(day);
      const weekdays = selected ? prev.weekdays.filter((item) => item !== day) : [...prev.weekdays, day];
      return { ...prev, weekdays };
    });
  }

  function addExplicitDate() {
    if (!newDateValue || ruleForm.dates.includes(newDateValue)) {
      return;
    }

    setRuleForm((prev) => ({
      ...prev,
      dates: [...prev.dates, newDateValue].sort(),
      dtstartDate: prev.dtstartDate || newDateValue,
    }));
  }

  function removeExplicitDate(date: string) {
    setRuleForm((prev) => ({
      ...prev,
      dates: prev.dates.filter((item) => item !== date),
    }));
  }

  async function saveSchedule(action: () => Promise<void>) {
    setScheduleError(null);
    try { await action(); }
    catch (error) { setScheduleError(apiErrorMessage(error, "Could not update the schedule. Please try again.")); }
  }

  async function handleRuleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    if (activeDoctorId == null || ruleGroupPending || ruleWritePending || ruleGroupUnavailable || renameGroupName != null) {
      return;
    }

    if (ruleForm.recurrenceType === "RRULE" && ruleForm.weekdays.length === 0) {
      window.alert("Select at least one weekday.");
      return;
    }

    const dates = ruleForm.recurrenceType === "DATES" ? resolveRuleDates(ruleForm) : [];
    if (ruleForm.recurrenceType === "DATES" && dates.length === 0) {
      window.alert("Set a valid date range or add at least one explicit date.");
      return;
    }

    const payload = buildRulePayload(ruleForm);
    await saveSchedule(async () => {
      if (editingRuleId == null) {
        const created = await createRule.mutateAsync(payload);
        setEditingRuleId(created.id);
        setDraftRuleActive(false);
      } else {
        await updateRule.mutateAsync({ ruleId: editingRuleId, payload });
      }
    });
  }

  async function handleDeleteRule() {
    if (editingRuleId == null || ruleGroupPending || ruleWritePending || !window.confirm("Delete this schedule rule?")) {
      return;
    }

    const ruleId = editingRuleId;
    await saveSchedule(async () => {
      await deleteRule.mutateAsync(ruleId);
      setDraftRuleActive(false);
      clearRuleForm();
    });
  }

  async function handleCreateGroup() {
    const name = newGroupName.trim();
    if (!isAdmin || activeDoctorId == null || ruleGroupPending || ruleWritePending || !name) {
      return;
    }

    setRuleGroupError(null);
    try {
      const group = await createRuleGroup.mutateAsync({ name });
      setRuleForm((prev) => ({ ...prev, groupId: String(group.id) }));
      setNewGroupName("");
    } catch (error) {
      setRuleGroupError(apiErrorMessage(error, "Could not create the group."));
    }
  }

  async function handleRenameGroup() {
    const name = renameGroupName?.trim();
    if (!isAdmin || !selectedRuleGroup || ruleGroupPending || ruleWritePending || !name) {
      return;
    }

    setRuleGroupError(null);
    try {
      await updateRuleGroup.mutateAsync({ groupId: selectedRuleGroup.id, payload: { name } });
      setRenameGroupName(null);
    } catch (error) {
      if (isAxiosError(error) && error.response?.status === 404) {
        clearRuleGroupSelection(selectedRuleGroup.id);
      }
      setRuleGroupError(apiErrorMessage(error, "Could not rename the group."));
    }
  }

  async function handleDeleteGroup() {
    if (!isAdmin || !selectedRuleGroup || ruleGroupPending || ruleWritePending) {
      return;
    }
    if (!window.confirm(`Delete the group "${selectedRuleGroup.name}"? Its rules will become ungrouped and active rules will stay active.`)) {
      return;
    }

    setRuleGroupError(null);
    try {
      await deleteRuleGroup.mutateAsync(selectedRuleGroup.id);
      clearRuleGroupSelection(selectedRuleGroup.id);
    } catch (error) {
      if (isAxiosError(error) && error.response?.status === 404) {
        clearRuleGroupSelection(selectedRuleGroup.id);
      }
      setRuleGroupError(apiErrorMessage(error, "Could not delete the group."));
    }
  }

  function clearRuleGroupSelection(groupId: number) {
    setRuleForm((prev) => prev.groupId === String(groupId) ? { ...prev, groupId: "" } : prev);
    setRenameGroupName(null);
  }

  function handleRuleGroupChange(groupId: string) {
    updateRuleForm("groupId", groupId);
    setRenameGroupName(null);
    setRuleGroupError(null);
  }

  function clearRuleForm() {
    if (ruleGroupPending || ruleWritePending) {
      return;
    }

    setEditingRuleId(null);
    setRenameGroupName(null);
    setRuleGroupError(null);
    setDraftRuleActive(false);
    setRuleForm(emptyRuleFormValues(currentDate, doctorZone));
    setNewDateValue(currentDate);
  }

  function updateOverrideForm<K extends keyof OverrideFormValues>(key: K, value: OverrideFormValues[K]) {
    setOverrideForm((prev) => ({ ...prev, [key]: value }));
  }

  function updateOverrideWindow(index: number, key: keyof TimeWindow, value: string | boolean) {
    setOverrideForm((prev) => ({
      ...prev,
      windows: prev.windows.map((window, windowIndex) => (windowIndex === index ? { ...window, [key]: value } : window)),
    }));
  }

  function addOverrideWindow() {
    setOverrideForm((prev) => ({
      ...prev,
      windows: [...prev.windows, { startTime: "09:00", endTime: "17:00", endsNextDay: false }],
    }));
  }

  function removeOverrideWindow(index: number) {
    setOverrideForm((prev) => ({
      ...prev,
      windows: prev.windows.filter((_, windowIndex) => windowIndex !== index),
    }));
  }

  function updateAppointmentForm<K extends keyof AppointmentFormValues>(key: K, value: AppointmentFormValues[K]) {
    setAppointmentError(null);
    setAppointmentForm((prev) => ({
      ...prev, [key]: value,
      ...(key === "localDate" || key === "startTime" ? { utcOffsetMinutes: undefined } : {}),
    }));
    if (selectedAppointmentId == null) {
      setDraftAppointmentActive(true);
    }
  }

  async function handleOverrideSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    if (activeDoctorId == null) {
      return;
    }

    const windows = overrideForm.mode === "CLOSED" ? [] : overrideForm.windows;
    const payload = {
      mode: overrideForm.mode,
      reason: overrideForm.reason.trim() || undefined,
      windows,
    };

    await saveSchedule(async () => {
      if (overrideForm.applyRange) {
        await updateOverrideRange.mutateAsync({
          fromDate: overrideForm.fromDate,
          toDate: overrideForm.toDate,
          ...payload,
        });
        return;
      }

      const updated = await updateOverride.mutateAsync({
        localDate: overrideForm.localDate,
        payload,
      });
      setSelectedOverrideId(updated.id);
    });
  }

  async function handleDeleteOverride() {
    if (!overrideForm.localDate || !window.confirm("Remove this override?")) {
      return;
    }

    await saveSchedule(async () => {
      await deleteOverride.mutateAsync(overrideForm.localDate);
      setSelectedOverrideId(null);
      setOverrideForm(defaultOverrideForm(overrideForm.localDate));
    });
  }

  async function handleAppointmentSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setAppointmentError(null);

    if (activeDoctorId == null) {
      setAppointmentError("Select a doctor before booking.");
      return;
    }

    if (!canBook) {
      setAppointmentError("This doctor is inactive and cannot accept new appointments.");
      return;
    }

    const validationError = validateAppointmentForm(appointmentForm, doctorZone);
    if (validationError) {
      setAppointmentError(validationError);
      return;
    }

    try {
      const created = await createAppointment.mutateAsync(buildAppointmentPayload(appointmentForm, activeDoctorId, doctorZone));
      setShowAppointments(true);
      editAppointment(created);
    } catch (error) {
      setAppointmentError(apiErrorMessage(error, "Could not book the appointment."));
    }
  }

  async function handleAppointmentStatusChange(status: AppointmentStatus) {
    if (selectedAppointmentId == null) {
      return;
    }

    setAppointmentError(null);

    try {
      const updated = await updateAppointmentStatus.mutateAsync({ id: selectedAppointmentId, payload: { status } });
      editAppointment(updated);
    } catch (error) {
      setAppointmentError(apiErrorMessage(error, "Could not update the appointment status."));
    }
  }

  function clearAppointmentForm() {
    setSelectedAppointmentId(null);
    setSelectedAppointmentSnapshot(null);
    setAppointmentEditor(null);
    setDraftAppointmentActive(false);
    setAppointmentError(null);
    setAppointmentForm(emptyAppointmentFormValues(currentDate, doctor?.defaultAppointmentMinutes ?? 30));
    if (initialAppointmentId != null) {
      setSearchParams((previous) => {
        const next = new URLSearchParams(previous);
        next.delete("appointmentId");
        next.delete("date");
        return next;
      }, { replace: true });
    }
  }

  const selectedRuleName = editingRuleId == null ? "New schedule rule" : "Edit schedule rule";
  const selectedOverrideName = selectedOverrideId == null ? "New override" : "Edit override";
  const selectedAppointmentName = selectedAppointmentId == null ? "New appointment" : `Appointment #${selectedAppointmentId}`;
  const appointmentZone = selectedDoctor(doctors, selectedAppointment?.doctorId ?? null)?.timeZone ?? doctorZone;
  const appointmentStarts = selectedAppointment ? DateTime.fromISO(selectedAppointment.startsAt, { zone: appointmentZone }) : null;
  const appointmentCanReschedule = selectedAppointment?.status === "PENDING" || selectedAppointment?.status === "CONFIRMED";
  const startOptions = appointmentStartOptions(appointmentForm, doctorZone);

  return (
    <section className="grid gap-5 px-1 md:px-4">
      <header className="flex flex-col gap-4 border-b border-slate-200 pb-5 xl:flex-row xl:items-end xl:justify-between">
        <div className="grid gap-2">
          <div className="flex items-center gap-3">
            <div className="grid h-10 w-10 place-items-center rounded bg-blue-100">
              <CalendarIcon color="#1d4ed8" />
            </div>
            <div>
              <h1 className="text-2xl font-semibold text-slate-950">Calendar</h1>
              <p className="text-sm text-slate-600">Manage doctor schedules, overrides, generated availability, and bookings.</p>
            </div>
          </div>
        </div>

        <div className="grid gap-2 sm:grid-cols-[minmax(220px,320px)_auto] sm:items-end">
          <label className="grid gap-1 text-sm font-medium text-slate-700">
            Doctor
            <select value={activeDoctorId ?? ""} onChange={handleDoctorChange} className="rounded border border-slate-300 bg-white px-3 py-2 text-sm shadow-sm">
              <option value="" disabled>Select doctor</option>
              {doctors.map((item) => (
                <option key={item.id} value={item.id}>
                  {item.fullName}{item.isActive ? "" : " (inactive)"}
                </option>
              ))}
            </select>
          </label>

          {doctor && (
            <div className="rounded border border-slate-200 bg-white px-3 py-2 text-sm text-slate-700">
              <span className="font-semibold">{doctor.timeZone}</span>
              <span className="mx-2 text-slate-300">/</span>
              {doctor.defaultAppointmentMinutes} min appointments
            </div>
          )}
        </div>
      </header>

      {scheduleError && <p role="alert" className="rounded border border-red-200 bg-red-50 p-3 text-sm text-red-700">{scheduleError}</p>}
      {(rulesQuery.isError || overridesQuery.isError || appointmentsQuery.isError || availabilityQuery.isError) && (
        <p role="alert" className="rounded border border-red-200 bg-red-50 p-3 text-sm text-red-700">
          Some calendar data could not be loaded. The calendar may be incomplete. <button type="button" className="underline" onClick={() => void Promise.all([rulesQuery.refetch(), overridesQuery.refetch(), appointmentsQuery.refetch(), ...(canBook ? [availabilityQuery.refetch()] : [])])}>Reload calendar</button>
        </p>
      )}
      {reviewBookings && doctor && (
        <DoctorDeactivationAppointments
          key={doctor.id}
          doctor={doctor}
          onSelect={(appointment) => {
            setShowAppointments(true);
            calendarRef.current?.getApi().gotoDate(appointment.startsAt);
            editAppointment(appointment);
            inspectorRef.current?.scrollIntoView({ block: "nearest" });
          }}
        />
      )}

      <div className="grid gap-5 xl:grid-cols-[minmax(0,1fr)_390px]">
        <div className="min-w-0 rounded-lg bg-white p-3 shadow-lg">
          <div className="mb-3 flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 pb-3">
            <div className="flex flex-wrap gap-2 text-sm">
              <ToggleButton label="Rules" checked={showRules} onChange={setShowRules} />
              <ToggleButton label="Overrides" checked={showOverrides} onChange={setShowOverrides} />
              <ToggleButton label="Appointments" checked={showAppointments} onChange={setShowAppointments} />
              {canBook && <ToggleButton label="Availability" checked={showAvailability} onChange={setShowAvailability} />}
            </div>

            <div className="text-sm text-slate-500">
              {loadingCalendar ? "Loading calendar..." : visibleRange ? `${visibleRange.fromDate} to ${visibleRange.toDate}` : "Waiting for calendar range"}
            </div>
          </div>

          <FullCalendar
            ref={calendarRef}
            plugins={[dayGridPlugin, timeGridPlugin, interactionPlugin, rrulePlugin, luxonPlugin]}
            initialDate={initialPosition?.date}
            initialView={initialPosition?.view ?? "timeGridWeek"}
            timeZone={doctorZone}
            firstDay={1}
            nowIndicator
            selectable={inspectorTab === "appointment" ? canBook : isAdmin}
            selectMirror
            allDaySlot
            slotMinTime="06:00:00"
            slotMaxTime="22:00:00"
            height="auto"
            eventDisplay="block"
            headerToolbar={{
              left: "prev,next today",
              center: "title",
              right: "dayGridMonth,timeGridWeek,timeGridDay",
            }}
            events={calendarEvents}
            datesSet={handleDatesSet}
            select={applySelection}
            eventClick={handleEventClick}
          />
        </div>

        <aside className="grid content-start gap-4">
          <div ref={inspectorRef} className="rounded-lg bg-white p-4 shadow-lg">
            {isAdmin && (
              <div className="grid grid-cols-3 rounded border border-slate-200 bg-slate-50 p-1 text-sm font-semibold">
                <button
                  type="button"
                  onClick={() => setInspectorTab("rule")}
                  className={inspectorTab === "rule" ? "rounded bg-white px-3 py-2 text-blue-700 shadow-sm" : "rounded px-3 py-2 text-slate-500"}
                >
                  Rules
                </button>
                <button
                  type="button"
                  onClick={() => setInspectorTab("override")}
                  className={inspectorTab === "override" ? "rounded bg-white px-3 py-2 text-blue-700 shadow-sm" : "rounded px-3 py-2 text-slate-500"}
                >
                  Overrides
                </button>
                <button
                  type="button"
                  onClick={showAppointmentInspector}
                  className={inspectorTab === "appointment" ? "rounded bg-white px-3 py-2 text-blue-700 shadow-sm" : "rounded px-3 py-2 text-slate-500"}
                >
                  Appointments
                </button>
              </div>
            )}

            {inspectorTab === "rule" ? (
              <form className="mt-4 grid gap-4" onSubmit={handleRuleSubmit}>
                <PanelHeading title={selectedRuleName} actionLabel="Clear" onAction={clearRuleForm} />

                <label className="grid gap-1 text-sm font-medium text-slate-700">
                  Name
                  <input value={ruleForm.name} onChange={(event) => updateRuleForm("name", event.target.value)} required className="rounded border border-slate-300 px-3 py-2" />
                </label>

                <div className="grid gap-2">
                  <label className="grid gap-1 text-sm font-medium text-slate-700">
                    Group
                    <select
                      value={ruleForm.groupId}
                      onChange={(event) => handleRuleGroupChange(event.target.value)}
                      disabled={ruleGroupPending || ruleWritePending}
                      className="rounded border border-slate-300 px-3 py-2"
                    >
                      <option value="">No group</option>
                      {ruleForm.groupId !== "" && !selectedRuleGroup && (
                        <option value={ruleForm.groupId} disabled>{ruleGroupUnavailable ? "Group unavailable" : "Loading group…"}</option>
                      )}
                      {ruleGroups.map((group) => (
                        <option key={group.id} value={group.id}>
                          {group.name}
                        </option>
                      ))}
                    </select>
                  </label>

                  {selectedRuleGroup && (
                    renameGroupName == null ? (
                      <div className="flex flex-wrap gap-2">
                        <button
                          type="button"
                          onClick={() => {
                            setRuleGroupError(null);
                            setRenameGroupName(selectedRuleGroup.name);
                          }}
                          disabled={ruleGroupPending || ruleWritePending}
                          className="rounded border border-slate-300 px-3 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50"
                        >
                          Rename group
                        </button>
                        <button
                          type="button"
                          onClick={() => void handleDeleteGroup()}
                          disabled={ruleGroupPending || ruleWritePending}
                          className="rounded border border-red-200 px-3 py-2 text-sm font-semibold text-red-700 hover:bg-red-50 disabled:opacity-50"
                        >
                          Delete group
                        </button>
                      </div>
                    ) : (
                      <div className="grid gap-2 rounded border border-slate-200 p-3">
                        <label className="grid gap-1 text-sm font-medium text-slate-700">
                          Group name
                          <input
                            value={renameGroupName}
                            onChange={(event) => setRenameGroupName(event.target.value)}
                            maxLength={200}
                            disabled={ruleGroupPending}
                            className="rounded border border-slate-300 px-3 py-2"
                          />
                        </label>
                        <div className="flex flex-wrap gap-2">
                          <button
                            type="button"
                            onClick={() => void handleRenameGroup()}
                            disabled={ruleGroupPending || !renameGroupName.trim() || renameGroupName.trim() === selectedRuleGroup.name}
                            className="rounded bg-slate-800 px-3 py-2 text-sm font-semibold text-white disabled:opacity-50"
                          >
                            Save group name
                          </button>
                          <button
                            type="button"
                            onClick={() => {
                              setRenameGroupName(null);
                              setRuleGroupError(null);
                            }}
                            disabled={ruleGroupPending}
                            className="rounded border border-slate-300 px-3 py-2 text-sm font-semibold text-slate-700 disabled:opacity-50"
                          >
                            Cancel rename
                          </button>
                        </div>
                      </div>
                    )
                  )}

                  {renameGroupName == null && (
                    <div className="grid grid-cols-[minmax(0,1fr)_auto] gap-2">
                      <input
                        value={newGroupName}
                        onChange={(event) => setNewGroupName(event.target.value)}
                        aria-label="New group name"
                        placeholder="New group"
                        maxLength={200}
                        disabled={activeDoctorId == null || ruleGroupPending || ruleWritePending}
                        className="rounded border border-slate-300 px-3 py-2 text-sm"
                      />
                      <button
                        type="button"
                        onClick={() => void handleCreateGroup()}
                        disabled={activeDoctorId == null || ruleGroupPending || ruleWritePending || !newGroupName.trim()}
                        className="rounded bg-slate-800 px-3 py-2 text-sm font-semibold text-white disabled:opacity-50"
                      >
                        Add
                      </button>
                    </div>
                  )}
                  {ruleGroupUnavailable && <p className="text-sm text-amber-800">Choose another group or select No group.</p>}
                  {ruleGroupError && <p role="alert" className="text-sm text-red-700">{ruleGroupError}</p>}
                </div>

                <div className="grid grid-cols-2 gap-2 text-sm">
                  <ModeButton active={ruleForm.recurrenceType === "RRULE"} label="Weekly" onClick={() => updateRuleRecurrenceType("RRULE")} />
                  <ModeButton active={ruleForm.recurrenceType === "DATES"} label="Dates" onClick={() => updateRuleRecurrenceType("DATES")} />
                </div>

                <div className="grid grid-cols-2 gap-3">
                  <label className="grid gap-1 text-sm font-medium text-slate-700">
                    Starts
                    <input type="date" value={ruleForm.dtstartDate} onChange={(event) => updateRuleForm("dtstartDate", event.target.value)} required className="rounded border border-slate-300 px-3 py-2" />
                  </label>
                  <label className="grid gap-1 text-sm font-medium text-slate-700">
                    Ends
                    <input type="date" value={ruleForm.untilDate} onChange={(event) => updateRuleForm("untilDate", event.target.value)} className="rounded border border-slate-300 px-3 py-2" />
                  </label>
                </div>

                {ruleForm.recurrenceType === "RRULE" ? (
                  <div className="grid gap-2">
                    <span className="text-sm font-medium text-slate-700">Weekdays</span>
                    <div className="grid grid-cols-7 gap-1">
                      {WEEKDAY_OPTIONS.map((day) => (
                        <button
                          key={day.value}
                          type="button"
                          onClick={() => toggleWeekday(day.value)}
                          className={[
                            "rounded border px-2 py-2 text-xs font-semibold",
                            ruleForm.weekdays.includes(day.value) ? "border-blue-600 bg-blue-600 text-white" : "border-slate-200 bg-white text-slate-600",
                          ].join(" ")}
                        >
                          {day.label}
                        </button>
                      ))}
                    </div>
                  </div>
                ) : (
                  <div className="grid gap-2">
                    <span className="text-sm font-medium text-slate-700">Explicit dates</span>
                    <div className="grid grid-cols-[1fr_auto] gap-2">
                      <input type="date" value={newDateValue} onChange={(event) => setNewDateValue(event.target.value)} className="rounded border border-slate-300 px-3 py-2" />
                      <button type="button" onClick={addExplicitDate} className="rounded bg-slate-800 px-3 py-2 text-sm font-semibold text-white">
                        Add
                      </button>
                    </div>
                    <div className="flex flex-wrap gap-2">
                      {ruleForm.dates.map((date) => (
                        <button key={date} type="button" onClick={() => removeExplicitDate(date)} className="rounded bg-slate-100 px-2 py-1 text-xs text-slate-700 hover:bg-red-100">
                          {date}
                        </button>
                      ))}
                    </div>
                  </div>
                )}

                <TimeWindowEditor
                  startTime={ruleForm.startTime}
                  endTime={ruleForm.endTime}
                  endsNextDay={ruleForm.endsNextDay}
                  onStartChange={(value) => updateRuleForm("startTime", value)}
                  onEndChange={(value) => updateRuleForm("endTime", value)}
                  onEndsNextDayChange={(value) => updateRuleForm("endsNextDay", value)}
                />

                <div className="grid grid-cols-[1fr_auto] gap-2">
                  <button type="submit" disabled={ruleWritePending || ruleGroupPending || ruleGroupUnavailable || renameGroupName != null || activeDoctorId == null} className="rounded bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700 disabled:bg-slate-300">
                    {editingRuleId == null ? "Create rule" : "Save rule"}
                  </button>
                  {editingRuleId != null && (
                    <button type="button" onClick={() => void handleDeleteRule()} disabled={ruleWritePending || ruleGroupPending} className="rounded border border-red-200 px-3 py-2 text-red-700 hover:bg-red-50 disabled:opacity-50">
                      <TrashIcon color="#b91c1c" />
                    </button>
                  )}
                </div>
              </form>
            ) : inspectorTab === "override" ? (
              <form className="mt-4 grid gap-4" onSubmit={handleOverrideSubmit}>
                <PanelHeading title={selectedOverrideName} actionLabel="Reset" onAction={() => setOverrideForm(defaultOverrideForm(currentDate))} />

                <label className="flex items-center gap-2 text-sm font-medium text-slate-700">
                  <input type="checkbox" checked={overrideForm.applyRange} onChange={(event) => updateOverrideForm("applyRange", event.target.checked)} />
                  Apply to date range
                </label>

                {overrideForm.applyRange ? (
                  <div className="grid grid-cols-2 gap-3">
                    <label className="grid gap-1 text-sm font-medium text-slate-700">
                      From
                      <input type="date" value={overrideForm.fromDate} onChange={(event) => updateOverrideForm("fromDate", event.target.value)} required className="rounded border border-slate-300 px-3 py-2" />
                    </label>
                    <label className="grid gap-1 text-sm font-medium text-slate-700">
                      To
                      <input type="date" value={overrideForm.toDate} onChange={(event) => updateOverrideForm("toDate", event.target.value)} required className="rounded border border-slate-300 px-3 py-2" />
                    </label>
                  </div>
                ) : (
                  <label className="grid gap-1 text-sm font-medium text-slate-700">
                    Date
                    <input type="date" value={overrideForm.localDate} onChange={(event) => updateOverrideForm("localDate", event.target.value)} required className="rounded border border-slate-300 px-3 py-2" />
                  </label>
                )}

                <div className="grid grid-cols-3 gap-2 text-sm">
                  <ModeButton active={overrideForm.mode === "CLOSED"} label="Closed" onClick={() => updateOverrideForm("mode", "CLOSED")} />
                  <ModeButton active={overrideForm.mode === "REPLACE"} label="Replace" onClick={() => updateOverrideForm("mode", "REPLACE")} />
                  <ModeButton active={overrideForm.mode === "ADD"} label="Add" onClick={() => updateOverrideForm("mode", "ADD")} />
                </div>

                <label className="grid gap-1 text-sm font-medium text-slate-700">
                  Reason
                  <input value={overrideForm.reason} onChange={(event) => updateOverrideForm("reason", event.target.value)} className="rounded border border-slate-300 px-3 py-2" />
                </label>

                {overrideForm.mode !== "CLOSED" && (
                  <div className="grid gap-3">
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-sm font-medium text-slate-700">Windows</span>
                      <button type="button" onClick={addOverrideWindow} className="inline-flex items-center gap-1 rounded bg-slate-800 px-2 py-1 text-xs font-semibold text-white">
                        <AddIcon size={16} color="#ffffff" />
                        Add
                      </button>
                    </div>

                    {overrideForm.windows.map((window, index) => (
                      <div key={`${window.startTime}-${index}`} className="grid gap-2 rounded border border-slate-200 p-3">
                        <TimeWindowEditor
                          startTime={timeInputValue(window.startTime)}
                          endTime={timeInputValue(window.endTime)}
                          endsNextDay={window.endsNextDay}
                          onStartChange={(value) => updateOverrideWindow(index, "startTime", value)}
                          onEndChange={(value) => updateOverrideWindow(index, "endTime", value)}
                          onEndsNextDayChange={(value) => updateOverrideWindow(index, "endsNextDay", value)}
                        />
                        {overrideForm.windows.length > 1 && (
                          <button type="button" onClick={() => removeOverrideWindow(index)} className="justify-self-start text-xs font-semibold text-red-700">
                            Remove window
                          </button>
                        )}
                      </div>
                    ))}
                  </div>
                )}

                <div className="grid grid-cols-[1fr_auto] gap-2">
                  <button type="submit" disabled={updateOverride.isPending || updateOverrideRange.isPending || activeDoctorId == null} className="rounded bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700 disabled:bg-slate-300">
                    Save override
                  </button>
                  {!overrideForm.applyRange && selectedOverrideId != null && (
                    <button type="button" onClick={() => void handleDeleteOverride()} className="rounded border border-red-200 px-3 py-2 text-red-700 hover:bg-red-50">
                      <TrashIcon color="#b91c1c" />
                    </button>
                  )}
                </div>
              </form>
            ) : selectedAppointmentId != null ? (
              <div className="mt-4 grid gap-4">
                <PanelHeading title={selectedAppointmentName} actionLabel="Clear" onAction={clearAppointmentForm} />
                {appointmentMissing ? (
                  <p role="alert" className="text-sm text-red-700">This appointment no longer exists.</p>
                ) : selectedAppointment ? (
                  <>
                    <p className="rounded border border-slate-200 bg-slate-50 px-3 py-2 text-sm text-slate-700">
                      <strong>{statusLabel(selectedAppointment.status)}</strong> · {selectedAppointment.doctorName}
                    </p>
                    <dl className="grid gap-3 break-words text-sm sm:grid-cols-2">
                      <div><dt className="font-medium">Starts</dt><dd>{appointmentStarts?.toLocaleString(DateTime.DATETIME_MED)} {appointmentStarts?.offsetNameShort}</dd></div>
                      <div><dt className="font-medium">Duration</dt><dd>{Math.round((Date.parse(selectedAppointment.endsAt) - Date.parse(selectedAppointment.startsAt)) / 60_000)} min</dd></div>
                      <div><dt className="font-medium">Patient name</dt><dd>{selectedAppointment.patientName || "—"}</dd></div>
                      <div><dt className="font-medium">Patient phone</dt><dd>{selectedAppointment.patientPhone || "—"}</dd></div>
                      <div><dt className="font-medium">Patient email</dt><dd>{selectedAppointment.patientEmail || "—"}</dd></div>
                      <div><dt className="font-medium">Reason</dt><dd>{selectedAppointment.reason || "—"}</dd></div>
                    </dl>
                    {isAdmin && (
                      appointmentEditor === "details" ? (
                        <AppointmentDetailsEditor
                          key={selectedAppointment.id}
                          appointment={selectedAppointment}
                          onSaved={editAppointment}
                          onCancel={() => setAppointmentEditor(null)}
                        />
                      ) : appointmentEditor === "reschedule" ? (
                        <AppointmentRescheduleForm
                          key={selectedAppointment.id}
                          appointment={selectedAppointment}
                          doctors={doctors}
                          onSaved={handleAppointmentRescheduled}
                          onCancel={() => setAppointmentEditor(null)}
                        />
                      ) : (
                        <div className="flex flex-wrap gap-2">
                          <button type="button" disabled={updateAppointmentStatus.isPending} onClick={() => setAppointmentEditor("details")} className="rounded border border-slate-300 px-3 py-2 text-sm font-semibold disabled:opacity-50">
                            Edit patient details
                          </button>
                          {appointmentCanReschedule && (
                            <button type="button" disabled={updateAppointmentStatus.isPending} onClick={() => setAppointmentEditor("reschedule")} className="rounded border border-slate-300 px-3 py-2 text-sm font-semibold disabled:opacity-50">
                              Reschedule appointment
                            </button>
                          )}
                        </div>
                      )
                    )}
                    {appointmentError && <p role="alert" className="rounded border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">{appointmentError}</p>}
                    {!appointmentEditor && (
                      appointmentStatusActions(selectedAppointment.status).length > 0 ? (
                        <div className="grid gap-2">
                          <span className="text-sm font-medium text-slate-700">Status actions</span>
                          <div className="grid gap-2 sm:grid-cols-2">
                            {appointmentStatusActions(selectedAppointment.status).map((action) => (
                              <button
                                key={action.status}
                                type="button"
                                onClick={() => void handleAppointmentStatusChange(action.status)}
                                disabled={updateAppointmentStatus.isPending}
                                className={statusActionClass(action.status)}
                              >
                                {action.label}
                              </button>
                            ))}
                          </div>
                        </div>
                      ) : (
                        <p className="rounded border border-slate-200 bg-slate-50 px-3 py-2 text-sm text-slate-600">No status actions available.</p>
                      )
                    )}
                    {isAdmin && (
                      <AppointmentEmailHistory key={selectedAppointment.id} appointment={selectedAppointment} zone={appointmentZone} />
                    )}
                  </>
                ) : (
                  <p role="status" className="text-sm text-slate-600">{appointmentQuery.isError ? "Could not load the appointment." : "Loading appointment…"}</p>
                )}
              </div>
            ) : (
              <form className="mt-4 grid gap-4" onSubmit={handleAppointmentSubmit}>
                <PanelHeading title={selectedAppointmentName} actionLabel="Clear" onAction={clearAppointmentForm} />

                {!canBook && doctor && (
                  <p className="rounded border border-amber-200 bg-amber-50 px-3 py-2 text-sm text-amber-900">
                    This doctor is inactive and cannot accept new appointments.
                  </p>
                )}

                <div className="grid grid-cols-2 gap-3">
                  <label className="grid gap-1 text-sm font-medium text-slate-700">
                    Date
                    <input
                      type="date"
                      value={appointmentForm.localDate}
                      onChange={(event) => updateAppointmentForm("localDate", event.target.value)}
                      required
                      disabled={!canBook}
                      className="rounded border border-slate-300 px-3 py-2 disabled:bg-slate-100"
                    />
                  </label>
                  <label className="grid gap-1 text-sm font-medium text-slate-700">
                    Starts
                    <input
                      type="time"
                      step={900}
                      value={appointmentForm.startTime}
                      onChange={(event) => updateAppointmentForm("startTime", event.target.value)}
                      required
                      disabled={!canBook}
                      className="rounded border border-slate-300 px-3 py-2 disabled:bg-slate-100"
                    />
                  </label>
                </div>

                {startOptions.length > 1 && (
                  <label className="grid gap-1 text-sm font-medium text-slate-700">
                    This time occurs twice — choose the UTC offset
                    <select value={appointmentForm.utcOffsetMinutes ?? ""} required
                      onChange={(event) => updateAppointmentForm("utcOffsetMinutes", event.target.value === "" ? undefined : Number(event.target.value))}
                      className="rounded border border-slate-300 px-3 py-2">
                      <option value="">Choose an occurrence</option>
                      {startOptions.map((start) => <option key={start.offset} value={start.offset}>{start.toFormat("HH:mm 'UTC'ZZ")}</option>)}
                    </select>
                  </label>
                )}
                <label className="grid gap-1 text-sm font-medium text-slate-700">
                  Duration
                  <input
                    type="number"
                    min={5}
                    max={240}
                    step={5}
                    value={appointmentForm.durationMinutes}
                    onChange={(event) => updateAppointmentForm("durationMinutes", Number(event.target.value))}
                    required
                    disabled={!canBook}
                    className="rounded border border-slate-300 px-3 py-2 disabled:bg-slate-100"
                  />
                </label>

                <div className="grid gap-3">
                  <label className="grid gap-1 text-sm font-medium text-slate-700">
                    Patient name
                    <input
                      value={appointmentForm.patientName}
                      onChange={(event) => updateAppointmentForm("patientName", event.target.value)}
                      disabled={!canBook}
                      className="rounded border border-slate-300 px-3 py-2 disabled:bg-slate-100"
                    />
                  </label>
                  <label className="grid gap-1 text-sm font-medium text-slate-700">
                    Patient phone
                    <input
                      value={appointmentForm.patientPhone}
                      onChange={(event) => updateAppointmentForm("patientPhone", event.target.value)}
                      disabled={!canBook}
                      className="rounded border border-slate-300 px-3 py-2 disabled:bg-slate-100"
                    />
                  </label>
                  <label className="grid gap-1 text-sm font-medium text-slate-700">
                    Patient email (optional)
                    <input
                      type="email"
                      maxLength={320}
                      value={appointmentForm.patientEmail}
                      onChange={(event) => updateAppointmentForm("patientEmail", event.target.value)}
                      disabled={!canBook}
                      className="rounded border border-slate-300 px-3 py-2 disabled:bg-slate-100"
                    />
                  </label>
                </div>

                <label className="grid gap-1 text-sm font-medium text-slate-700">
                  Reason
                  <textarea
                    value={appointmentForm.reason}
                    onChange={(event) => updateAppointmentForm("reason", event.target.value)}
                    rows={3}
                    disabled={!canBook}
                    className="resize-none rounded border border-slate-300 px-3 py-2 disabled:bg-slate-100"
                  />
                </label>

                {appointmentError && <p className="rounded border border-red-200 bg-red-50 px-3 py-2 text-sm font-semibold text-red-700">{appointmentError}</p>}

                <button
                  type="submit"
                  disabled={createAppointment.isPending || !canBook}
                  className="rounded bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700 disabled:bg-slate-300"
                >
                  Book appointment
                </button>
              </form>
            )}
          </div>

          <div className="rounded-lg bg-white p-4 shadow-lg">
            <h2 className="text-sm font-semibold uppercase text-slate-500">Current rules</h2>
            <div className="mt-3 grid gap-2">
              {(rulesQuery.data ?? []).length === 0 && <p className="text-sm text-slate-500">No schedule rules for this doctor.</p>}
              {(rulesQuery.data ?? []).map((rule) => {
                const content = (
                  <>
                    <span className="font-semibold text-slate-900">{rule.name}</span>
                    <span className="ml-2 text-xs text-slate-500">{rule.recurrenceType}</span>
                    <span className="mt-1 block text-xs text-slate-500">
                      {timeInputValue(rule.startTime)}-{timeInputValue(rule.endTime)}
                    </span>
                  </>
                );
                const cardClass = "rounded border border-slate-200 px-3 py-2 text-left text-sm";
                return isAdmin ? (
                  <button key={rule.id} type="button" onClick={() => editRule(rule)} className={`${cardClass} hover:border-blue-300 hover:bg-blue-50`}>
                    {content}
                  </button>
                ) : (
                  <div key={rule.id} className={cardClass}>{content}</div>
                );
              })}
            </div>
          </div>
        </aside>
      </div>
    </section>
  );
}

function parseWeeklyDays(rrule: string | null): WeekdayCode[] | null {
  if (!rrule) {
    return null;
  }

  const byDay = rrule
    .split(";")
    .find((part) => part.toUpperCase().startsWith("BYDAY="))
    ?.split("=")[1];

  if (!byDay) {
    return null;
  }

  const days = byDay.split(",").filter((day): day is WeekdayCode => WEEKDAY_OPTIONS.some((option) => option.value === day));
  return days.length > 0 ? days : null;
}

type ToggleButtonProps = {
  label: string;
  checked: boolean;
  onChange: (checked: boolean) => void;
};

function ToggleButton({ label, checked, onChange }: ToggleButtonProps) {
  return (
    <label className={["inline-flex cursor-pointer items-center gap-2 rounded border px-3 py-2", checked ? "border-blue-200 bg-blue-50 text-blue-800" : "border-slate-200 bg-white text-slate-500"].join(" ")}>
      <input type="checkbox" checked={checked} onChange={(event) => onChange(event.target.checked)} className="h-4 w-4" />
      {label}
    </label>
  );
}

type PanelHeadingProps = {
  title: string;
  actionLabel: string;
  onAction: () => void;
};

function PanelHeading({ title, actionLabel, onAction }: PanelHeadingProps) {
  return (
    <div className="flex items-center justify-between gap-3">
      <h2 className="text-lg font-semibold text-slate-950">{title}</h2>
      <button type="button" onClick={onAction} className="rounded border border-slate-200 px-3 py-1.5 text-sm text-slate-600 hover:bg-slate-50">
        {actionLabel}
      </button>
    </div>
  );
}

type ModeButtonProps = {
  active: boolean;
  label: string;
  onClick: () => void;
};

function ModeButton({ active, label, onClick }: ModeButtonProps) {
  return (
    <button type="button" onClick={onClick} className={["rounded border px-3 py-2 font-semibold", active ? "border-blue-600 bg-blue-600 text-white" : "border-slate-200 bg-white text-slate-600"].join(" ")}>
      {label}
    </button>
  );
}

function statusActionClass(status: AppointmentStatus) {
  const base = "rounded border px-3 py-2 text-sm font-semibold disabled:cursor-not-allowed disabled:opacity-60";
  if (status === "CANCELLED") {
    return `${base} border-red-200 text-red-700 hover:bg-red-50`;
  }

  if (status === "NO_SHOW") {
    return `${base} border-slate-300 text-slate-700 hover:bg-slate-50`;
  }

  return `${base} border-blue-200 text-blue-700 hover:bg-blue-50`;
}

type TimeWindowEditorProps = {
  startTime: string;
  endTime: string;
  endsNextDay: boolean;
  onStartChange: (value: string) => void;
  onEndChange: (value: string) => void;
  onEndsNextDayChange: (value: boolean) => void;
};

function TimeWindowEditor({ startTime, endTime, endsNextDay, onStartChange, onEndChange, onEndsNextDayChange }: TimeWindowEditorProps) {
  return (
    <div className="grid gap-3">
      <div className="grid grid-cols-2 gap-3">
        <label className="grid gap-1 text-sm font-medium text-slate-700">
          Start time
          <input type="time" value={startTime} onChange={(event) => onStartChange(event.target.value)} required className="rounded border border-slate-300 px-3 py-2" />
        </label>
        <label className="grid gap-1 text-sm font-medium text-slate-700">
          End time
          <input type="time" value={endTime} onChange={(event) => onEndChange(event.target.value)} required className="rounded border border-slate-300 px-3 py-2" />
        </label>
      </div>
      <label className="flex items-center gap-2 text-sm font-medium text-slate-700">
        <input type="checkbox" checked={endsNextDay} onChange={(event) => onEndsNextDayChange(event.target.checked)} />
        Ends next day
      </label>
    </div>
  );
}
