package com.example.sd_24_striker_be.common.bill;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CarrierCodeTest {
    @Test
    void normalizesKnownCarriersAndKeepsCustomCarrierNames() {
        assertEquals("GHN", CarrierCode.normalizeOrCustomName("  ghn  "));
        assertEquals("Ninja Van", CarrierCode.normalizeOrCustomName("  Ninja   Van "));
        assertEquals("", CarrierCode.normalizeOrCustomName(null));
    }
}
