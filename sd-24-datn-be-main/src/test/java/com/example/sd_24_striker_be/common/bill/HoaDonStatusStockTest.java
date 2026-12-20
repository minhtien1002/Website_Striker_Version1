package com.example.sd_24_striker_be.common.bill;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HoaDonStatusStockTest {

    @Test
    void pendingOnlineOrderDoesNotCountAsStockDeducted() {
        assertFalse(HoaDonStatus.isStockDeducted(HoaDonStatus.HOA_DON_CHO));
        assertFalse(HoaDonStatus.isStockDeducted(HoaDonStatus.CHO_XAC_NHAN));
    }

    @Test
    void stockIsDeductedAfterOrderIsConfirmedForFulfillment() {
        assertTrue(HoaDonStatus.isStockDeducted(HoaDonStatus.DA_XAC_NHAN));
        assertTrue(HoaDonStatus.isStockDeducted(HoaDonStatus.DA_HOAN_THANH));
    }
}
