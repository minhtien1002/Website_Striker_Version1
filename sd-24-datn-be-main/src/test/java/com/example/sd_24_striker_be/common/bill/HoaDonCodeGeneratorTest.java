package com.example.sd_24_striker_be.common.bill;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HoaDonCodeGeneratorTest {

    @Test
    void formatsDatabaseIdAsCanonicalInvoiceCode() {
        assertEquals("HD000074", HoaDonCodeGenerator.fromId(74));
        assertEquals("HD1234567", HoaDonCodeGenerator.fromId(1_234_567));
    }

    @Test
    void rejectsMissingOrNonPositiveIds() {
        assertThrows(IllegalArgumentException.class, () -> HoaDonCodeGenerator.fromId(null));
        assertThrows(IllegalArgumentException.class, () -> HoaDonCodeGenerator.fromId(0));
        assertThrows(IllegalArgumentException.class, () -> HoaDonCodeGenerator.fromId(-1));
    }
}
