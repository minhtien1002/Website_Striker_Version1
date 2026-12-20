package com.example.sd_24_striker_be.common.bill;

import java.util.Arrays;
import java.util.Optional;

/** Mã chuẩn cho hãng vận chuyển phổ biến; tên hãng khác vẫn được lưu nguyên trong hoa_don.don_vi_van_chuyen. */
public enum CarrierCode {
    GHN("GHN", "Giao Hàng Nhanh"),
    GHTK("GHTK", "Giao Hàng Tiết Kiệm"),
    VIETTEL_POST("VIETTEL_POST", "Viettel Post"),
    SPX("SPX", "SPX Express"),
    NOI_BO("NOI_BO", "Giao hàng nội bộ");

    private final String code;
    private final String label;

    CarrierCode(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public String getCode() { return code; }
    public String getLabel() { return label; }

    public static Optional<CarrierCode> fromCode(String value) {
        if (value == null) return Optional.empty();
        return Arrays.stream(values())
                .filter(carrier -> carrier.code.equalsIgnoreCase(value.trim()))
                .findFirst();
    }

    /** Normalize known codes while preserving a user-entered third-party carrier name. */
    public static String normalizeOrCustomName(String value) {
        if (value == null) return "";
        String normalized = value.trim().replaceAll("\\s+", " ");
        return fromCode(normalized).map(CarrierCode::getCode).orElse(normalized);
    }
}
