package com.example.sd_24_striker_be.dto.returns;

import lombok.Data;

@Data
public class SettlementRequest {
    private String phuongThucHoan;
    private String phuongThucThuThem;
    private Boolean daXacNhanHoanTien;
    private Boolean daXacNhanThuThem;
    private String ghiChu;
}
