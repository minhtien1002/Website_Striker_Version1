package com.example.sd_24_striker_be.service.account.Client.impl.KhachHang;

import com.example.sd_24_striker_be.dto.account.request.KhachHang.KhachHangProfileUpdateRequest;
import com.example.sd_24_striker_be.dto.account.response.KhachHang.KhachHangProfileResponse;
import com.example.sd_24_striker_be.modal.account.KhachHang;
import com.example.sd_24_striker_be.modal.account.TaiKhoan;
import com.example.sd_24_striker_be.repository.account.DiaChiKhachHangRepository;
import com.example.sd_24_striker_be.repository.account.KhachHang.KhachHangRepository;
import com.example.sd_24_striker_be.repository.account.TaiKhoanRepository;
import com.example.sd_24_striker_be.repository.bill.HoaDonChiTietRepository;
import com.example.sd_24_striker_be.repository.bill.HoaDonRepository;
import com.example.sd_24_striker_be.repository.bill.LichSuHoaDonRepository;
import com.example.sd_24_striker_be.service.bill.HoaDonService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KhachHangClientProfileUpdateTest {

    @Mock private KhachHangRepository khachHangRepository;
    @Mock private TaiKhoanRepository taiKhoanRepository;
    @Mock private DiaChiKhachHangRepository diaChiKhachHangRepository;
    @Mock private HoaDonRepository hoaDonRepository;
    @Mock private HoaDonChiTietRepository hoaDonChiTietRepository;
    @Mock private LichSuHoaDonRepository lichSuHoaDonRepository;
    @Mock private HoaDonService hoaDonService;

    @InjectMocks private KhachHangClientService service;

    @Test
    void updateCustomerProfilePersistsAccountAndCustomerFieldsAndReturnsSavedValues() {
        TaiKhoan account = new TaiKhoan();
        account.setId(42);
        account.setEmail("old@example.com");
        account.setSoDienThoai("0900000000");

        KhachHang customer = new KhachHang();
        customer.setId(73);
        customer.setTaiKhoan(account);
        customer.setTen("Tên cũ");

        when(taiKhoanRepository.existsByEmailAndIdNot("new@example.com", 42)).thenReturn(false);
        when(taiKhoanRepository.existsBySoDienThoaiAndIdNot("0912345678", 42)).thenReturn(false);
        when(khachHangRepository.findByTaiKhoan(account)).thenReturn(Optional.of(customer));
        when(diaChiKhachHangRepository.findDefaultByKhachHangId(73)).thenReturn(Optional.empty());

        KhachHangProfileUpdateRequest request = new KhachHangProfileUpdateRequest();
        request.setTen("  Nguyễn Văn An  ");
        request.setEmail(" new@example.com ");
        request.setSoDienThoai("0912345678");
        request.setNgaySinh(LocalDate.of(1996, 12, 4));
        request.setGioiTinh((short) 1);
        request.setCccd("012345678901");

        KhachHangProfileResponse response = service.updateCustomerProfile(account, request);

        verify(taiKhoanRepository).save(account);
        verify(khachHangRepository).save(customer);
        assertEquals("new@example.com", account.getEmail());
        assertEquals("0912345678", account.getSoDienThoai());
        assertEquals("Nguyễn Văn An", customer.getTen());
        assertEquals("012345678901", customer.getCccd());
        assertEquals("Nguyễn Văn An", response.getTen());
        assertEquals("new@example.com", response.getEmail());
        assertEquals("0912345678", response.getSoDienThoai());
        assertEquals(LocalDate.of(1996, 12, 4), response.getNgaySinh().toLocalDate());
    }
}
