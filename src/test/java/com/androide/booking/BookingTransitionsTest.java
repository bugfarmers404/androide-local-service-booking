package com.androide.booking;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BookingTransitionsTest {
    @Test void providerCanAcceptOrRejectPendingBooking() {
        assertTrue(BookingTransitions.allows("PROVIDER", "PENDING", "ACCEPTED", false));
        assertTrue(BookingTransitions.allows("PROVIDER", "PENDING", "REJECTED", false));
        assertFalse(BookingTransitions.allows("PROVIDER", "PENDING", "COMPLETED", false));
    }

    @Test void providerCanCompleteOnlyAcceptedBooking() {
        assertTrue(BookingTransitions.allows("PROVIDER", "ACCEPTED", "COMPLETED", false));
        assertFalse(BookingTransitions.allows("PROVIDER", "REJECTED", "COMPLETED", false));
    }

    @Test void customerCanCancelPendingAndAcceptedBookingsOnlyInTime() {
        assertTrue(BookingTransitions.allows("CUSTOMER", "PENDING", "CANCELLED", false));
        assertTrue(BookingTransitions.allows("CUSTOMER", "ACCEPTED", "CANCELLED", true));
        assertFalse(BookingTransitions.allows("CUSTOMER", "ACCEPTED", "CANCELLED", false));
        assertFalse(BookingTransitions.allows("CUSTOMER", "COMPLETED", "CANCELLED", true));
    }

    @Test void adminCanSetAnyKnownStatusButUnknownStatusesAreRejected() {
        assertTrue(BookingTransitions.allows("ADMIN", "COMPLETED", "PENDING", false));
        assertFalse(BookingTransitions.allows("ADMIN", "PENDING", "UNKNOWN", false));
        assertFalse(BookingTransitions.allows("GUEST", "PENDING", "CANCELLED", true));
    }
}
