package com.labourproject.project.entity;

import java.util.Arrays;
import java.util.List;
import java.util.Map;


public class JobStatus {

    
    public static final String OPEN = "OPEN";
    public static final String QUOTES_AVAILABLE = "QUOTES_AVAILABLE";
    public static final String ASSIGNED = "ASSIGNED";
    public static final String IN_PROGRESS = "IN_PROGRESS";
    public static final String COMPLETED = "COMPLETED";
    public static final String CANCELLED = "CANCELLED";
    public static final String LEGACY_PENDING = "PENDING";
    public static final String LEGACY_ACCEPTED = "ACCEPTED";
    public static final String LEGACY_QUOTE_RECEIVED = "QUOTE_RECEIVED";

    
    public static final Map<String, List<String>> VALID_TRANSITIONS =
        Map.of(
            OPEN,         Arrays.asList(ASSIGNED, CANCELLED),
            QUOTES_AVAILABLE, Arrays.asList(ASSIGNED, CANCELLED),
            ASSIGNED,     Arrays.asList(IN_PROGRESS, CANCELLED),
            IN_PROGRESS,  Arrays.asList(COMPLETED, CANCELLED),
            COMPLETED,    Arrays.asList(), 
            CANCELLED,    Arrays.asList(),
            LEGACY_PENDING, Arrays.asList(ASSIGNED, CANCELLED),
            LEGACY_ACCEPTED, Arrays.asList(ASSIGNED, CANCELLED),
            LEGACY_QUOTE_RECEIVED, Arrays.asList(ASSIGNED, IN_PROGRESS, LEGACY_PENDING)
        );

    
    public static boolean isValid(String status) {
        return VALID_TRANSITIONS.containsKey(status);
    }

    public static boolean isValidTransition(String current,
                                             String next) {
        List<String> allowed = VALID_TRANSITIONS.get(current);
        return allowed != null && allowed.contains(next);
    }
}