package com.example.sd_24_striker_be.service.auth;

import com.example.sd_24_striker_be.common.bill.HoaDonStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CustomerSessionServiceTest {
    @Test
    void cancellationRequiresAnIssuedSessionAndOnlyPendingConfirmationIsAllowed() {
        CustomerSessionService sessions = new CustomerSessionService();
        String token = sessions.issue(23);

        assertEquals(23, sessions.requireAccountId("Bearer " + token));
        assertThrows(SecurityException.class, () -> sessions.requireAccountId("Bearer unknown"));
        assertEquals(1, HoaDonStatus.CUSTOMER_CANCELLABLE_FROM.size());
        assertTrue(HoaDonStatus.CUSTOMER_CANCELLABLE_FROM.contains(HoaDonStatus.CHO_XAC_NHAN));
        assertFalse(HoaDonStatus.CUSTOMER_CANCELLABLE_FROM.contains(HoaDonStatus.DA_XAC_NHAN));

        sessions.revoke("Bearer " + token);
        assertThrows(SecurityException.class, () -> sessions.requireAccountId("Bearer " + token));
    }
}
