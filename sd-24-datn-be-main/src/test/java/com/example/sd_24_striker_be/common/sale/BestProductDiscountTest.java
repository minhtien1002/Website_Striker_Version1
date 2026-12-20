package com.example.sd_24_striker_be.common.sale;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BestProductDiscountTest {
    @Test
    void campaignWinsWhenItSavesMoreThanMerchandiseVoucher() {
        var decision = BestProductDiscount.choose(money("1000"), money("800"), money("150"));

        assertEquals(money("800"), decision.merchandiseSubtotal());
        assertEquals(money("200"), decision.campaignSavings());
        assertEquals(money("0"), decision.voucherSavings());
        assertFalse(decision.voucherApplied());
    }

    @Test
    void merchandiseVoucherWinsWhenItSavesMoreThanCampaign() {
        var decision = BestProductDiscount.choose(money("1000"), money("800"), money("250"));

        assertEquals(money("750"), decision.merchandiseSubtotal());
        assertEquals(money("0"), decision.campaignSavings());
        assertEquals(money("250"), decision.voucherSavings());
        assertTrue(decision.voucherApplied());
    }

    @Test
    void campaignWinsTieSoVoucherIsNotConsumed() {
        var decision = BestProductDiscount.choose(money("1000"), money("800"), money("200"));

        assertEquals(money("800"), decision.merchandiseSubtotal());
        assertFalse(decision.voucherApplied());
        assertEquals(money("0"), decision.voucherSavings());
    }

    @Test
    void voucherDiscountIsCappedAtMerchandiseTotal() {
        var decision = BestProductDiscount.choose(money("1000"), money("900"), money("1500"));

        assertEquals(money("0"), decision.merchandiseSubtotal());
        assertEquals(money("1000"), decision.voucherSavings());
        assertTrue(decision.voucherApplied());
    }

    private static BigDecimal money(String value) {
        return new BigDecimal(value);
    }
}
