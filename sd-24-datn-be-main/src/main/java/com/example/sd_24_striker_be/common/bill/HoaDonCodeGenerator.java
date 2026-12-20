package com.example.sd_24_striker_be.common.bill;

import java.util.Locale;

/** Creates the canonical invoice code from its database-generated ID. */
public final class HoaDonCodeGenerator {

    private HoaDonCodeGenerator() {
    }

    public static String fromId(Integer invoiceId) {
        if (invoiceId == null || invoiceId <= 0) {
            throw new IllegalArgumentException("Invoice ID must be a positive number");
        }
        return String.format(Locale.ROOT, "HD%06d", invoiceId);
    }
}
