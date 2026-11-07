package com.terminko.backend.shared;

public final class ApiEndpoints {
    private ApiEndpoints() {}

    private static final String API_BASE = "/api";

    public static final class Specializations {
        private Specializations() {}

        private static final String BASE = API_BASE + "/specializations";

        public static final String GET_ALL = BASE;

        public static final String GET_BY_ID = BASE + "/{id}";

        public static final String POST = BASE;

        public static final String PUT = BASE + "/{id}";

        public static final String DELETE = BASE + "/{id}";

        public static final String GET_COUNT = BASE + "/count";
    }

    public static final class Calls {
        private Calls() {
        }

        private static final String BASE = API_BASE + "/calls";

        public static final String POST = BASE;

        public static final String POST_MESSAGE = BASE + "/{id}/messages";

        public static final String POST_TRANSCRIPT = BASE + "/messages";

        public static final String GET_MESSAGES = POST_MESSAGE;

        public static final String GET_BY_ID = BASE + "/{id}";

        public static final String UPDATE_STATUS = GET_BY_ID + "/status";

        public static final String GET_ALL = BASE;

        public static final String GET_COUNT = BASE + "/count";

        public static final String GET_AVG_DURATION = BASE + "/avg-duration";
    }

    public static final class Doctors {
        private Doctors() {
        }

        private static final String BASE = API_BASE + "/doctors";

        public static final String GET_ALL = BASE;

        public static final String GET_BY_ID = BASE + "/{id}";

        public static final String CREATE = BASE;

        public static final String PUT = BASE + "/{id}";

        public static final String ACTIVE = BASE + "/{id}/active";

        public static final String GET_COUNT = BASE + "/count";

        public static final String GET_WORKING_COUNT = GET_COUNT + "/working";

        public static final String GET_ON_LEAVE_COUNT = GET_COUNT + "/on-leave";
    }

    public static final class Scheduling{
        private Scheduling() {}

        private static final String DOCTOR_BASE = API_BASE + "/doctors/{doctorId}";

        public static final String RULE_GROUPS = DOCTOR_BASE + "/schedule-rule-groups";

        public static final String RULE_GROUP = RULE_GROUPS + "/{groupId}";

        public static final String RULES = DOCTOR_BASE + "/schedule-rules";

        public static final String RULE = RULES + "/{ruleId}";

        public static final String OVERRIDES = DOCTOR_BASE + "/schedule-overrides";

        public static final String OVERRIDES_RANGE = DOCTOR_BASE + "/schedule-overrides-range";

        public static final String OVERRIDE = OVERRIDES + "/{localDate}";

        public static final String AVAILABILITY = API_BASE + "/availability";

        public static final String AVAILABLE_DOCTORS = AVAILABILITY + "/available-doctors";

        public static final String APPOINTMENTS = API_BASE + "/appointments";

        public static final String APPOINTMENT = APPOINTMENTS + "/{id}";

        public static final String APPOINTMENT_RESCHEDULE = APPOINTMENT + "/reschedule";
        public static final String APPOINTMENT_DETAILS = APPOINTMENT + "/details";

        public static final String APPOINTMENT_STATUS = APPOINTMENT + "/status";

        public static final String APPOINTMENT_EMAIL_NOTIFICATIONS = APPOINTMENT + "/email-notifications";
    }
}
