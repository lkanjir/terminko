package com.terminko.backend.shared;

import java.util.prefs.BackingStoreException;

public final class ApiEndpoints {
    private ApiEndpoints() {}

    private static final String apiBase = "/api";

    public static final class Specializations{
        private static final String base = apiBase + "/specializations";
        private static final String GetAll= base;
    }
}
