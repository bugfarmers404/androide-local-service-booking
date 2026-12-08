package com.androide.booking;

import java.util.Set;

public final class BookingTransitions {
    private static final Set<String> STATUSES = Set.of("PENDING", "ACCEPTED", "REJECTED", "COMPLETED", "CANCELLED");

    private BookingTransitions() {}

    public static boolean isKnownStatus(String status) { return STATUSES.contains(status); }

    public static boolean allows(String role, String previous, String next, boolean acceptedCancellationAllowed) {
        if (!STATUSES.contains(next)) return false;
        if ("ADMIN".equals(role)) return true;
        if ("PROVIDER".equals(role)) {
            return previous.equals("PENDING") && Set.of("ACCEPTED", "REJECTED").contains(next)
                    || previous.equals("ACCEPTED") && next.equals("COMPLETED");
        }
        if ("CUSTOMER".equals(role) && next.equals("CANCELLED")) {
            return previous.equals("PENDING") || previous.equals("ACCEPTED") && acceptedCancellationAllowed;
        }
        return false;
    }
}
