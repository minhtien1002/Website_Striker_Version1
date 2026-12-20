package com.example.sd_24_striker_be.common.sale;

import java.math.BigDecimal;

/**
 * Resolves the mutually exclusive merchandise discount: active campaign price or
 * one merchandise voucher. Shipping vouchers are deliberately calculated elsewhere.
 */
public final class BestProductDiscount {
    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private BestProductDiscount() {
    }

    public static final class Decision {
        private final BigDecimal merchandiseSubtotal;
        private final BigDecimal campaignSavings;
        private final BigDecimal voucherSavings;
        private final boolean voucherApplied;

        public Decision(BigDecimal merchandiseSubtotal,
                        BigDecimal campaignSavings,
                        BigDecimal voucherSavings,
                        boolean voucherApplied) {
            this.merchandiseSubtotal = merchandiseSubtotal;
            this.campaignSavings = campaignSavings;
            this.voucherSavings = voucherSavings;
            this.voucherApplied = voucherApplied;
        }

        public BigDecimal merchandiseSubtotal() {
            return merchandiseSubtotal;
        }

        public BigDecimal campaignSavings() {
            return campaignSavings;
        }

        public BigDecimal voucherSavings() {
            return voucherSavings;
        }

        public boolean voucherApplied() {
            return voucherApplied;
        }
    }

    public static Decision choose(BigDecimal regularSubtotal,
                                  BigDecimal campaignSubtotal,
                                  BigDecimal voucherSavings) {
        BigDecimal regular = nonNegative(regularSubtotal);
        BigDecimal campaign = nonNegative(campaignSubtotal).min(regular);
        BigDecimal campaignDiscount = regular.subtract(campaign);
        BigDecimal voucherDiscount = nonNegative(voucherSavings).min(regular);

        // A tie keeps the automatic campaign and leaves the customer's voucher unused.
        if (voucherDiscount.compareTo(campaignDiscount) > 0) {
            return new Decision(regular.subtract(voucherDiscount), ZERO, voucherDiscount, true);
        }
        return new Decision(campaign, campaignDiscount, ZERO, false);
    }

    private static BigDecimal nonNegative(BigDecimal value) {
        return value == null ? ZERO : value.max(ZERO);
    }
}
