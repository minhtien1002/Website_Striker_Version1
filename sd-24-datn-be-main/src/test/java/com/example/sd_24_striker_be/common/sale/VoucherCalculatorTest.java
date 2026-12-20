package com.example.sd_24_striker_be.common.sale;

import com.example.sd_24_striker_be.modal.sale.PhieuGiamGia;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class VoucherCalculatorTest {
    private static PhieuGiamGia activeVoucher(Instant end) {
        return PhieuGiamGia.builder()
                .trangThai(true)
                .deleted(false)
                .soLuongDung(1)
                .ngayBatDau(Instant.parse("2026-01-01T00:00:00Z"))
                .ngayKetThuc(end)
                .build();
    }

    @Test
    void shippingVoucherCannotDiscountMoreThanShippingFee() {
        PhieuGiamGia voucher = PhieuGiamGia.builder()
                .loaiApDung("PHI_VAN_CHUYEN")
                .loaiPhieuGiamGia("SO_TIEN_CO_DINH")
                .phanTramGiamGia(40000.0).build();

        assertEquals(new BigDecimal("20000"), VoucherCalculator.discountAmount(
                voucher, new BigDecimal("300000"), new BigDecimal("20000")));
        assertEquals(BigDecimal.ZERO, VoucherCalculator.discountAmount(
                voucher, new BigDecimal("300000"), BigDecimal.ZERO));
    }

    @Test
    void dateOnlyVoucherEndIncludesFinalInstantOfLocalDay() {
        ZoneId zone = ZoneId.of("Asia/Ho_Chi_Minh");
        LocalDate endDate = LocalDate.of(2026, 12, 6);
        Instant endOfDay = VoucherCalculator.endOfDay(endDate, zone);

        assertEquals(endDate.plusDays(1).atStartOfDay(zone).toInstant().minusNanos(1_000), endOfDay);
        assertNull(VoucherCalculator.validate(activeVoucher(endOfDay), BigDecimal.ZERO, endOfDay));
        assertEquals("Phiếu giảm giá đã hết hạn", VoucherCalculator.validate(
                activeVoucher(endOfDay), BigDecimal.ZERO, endOfDay.plusNanos(1)));
    }

    @Test
    void expiredVoucherIsRejectedWhenPaymentIsRevalidated() {
        Instant now = Instant.parse("2026-12-06T12:00:00Z");
        assertEquals("Phiếu giảm giá đã hết hạn", VoucherCalculator.validate(
                activeVoucher(now.minusNanos(1)), BigDecimal.ZERO, now));
    }
}
