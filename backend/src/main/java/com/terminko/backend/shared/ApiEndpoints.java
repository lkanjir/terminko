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
    }

    public static final class Calls {
        private Calls() {
        }

        private static final String BASE = API_BASE + "/calls";

        public static final String POST = BASE;

        public static final String POST_MESSAGE = BASE + "/{id}/messages";

        public static final String GET_BY_ID = BASE + "/{id}";

        public static final String GET_ALL = BASE;
    }
        public static final class Doctors {
            private Doctors() {
            }

            private static final String BASE = API_BASE + "/doctors";

            public static final String GET_ALL = BASE;

            public static final String GET_BY_ID = BASE + "/{id}";

            public static final String CREATE = BASE;
            public static final String PUT = BASE + "/{id}";
        }
    }
