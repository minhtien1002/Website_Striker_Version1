package com.example.sd_24_striker_be.dto.account.request.KhachHang;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class KhachHangProfileUpdateRequest {
    private String ten;
    private String email;
    private String soDienThoai;
    private LocalDate ngaySinh;
    private Short gioiTinh;
    private String cccd;
}
