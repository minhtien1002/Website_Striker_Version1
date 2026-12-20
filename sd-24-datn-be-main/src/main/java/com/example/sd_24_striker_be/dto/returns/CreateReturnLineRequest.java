package com.example.sd_24_striker_be.dto.returns;

import lombok.Data;

@Data
public class CreateReturnLineRequest {
    private Integer hoaDonChiTietId;
    private Integer soLuong;
    private Integer ctspMoiId;
    /** Used by staff for a POS inspection; customer online requests leave it null. */
    private String tinhTrangHang;
}
