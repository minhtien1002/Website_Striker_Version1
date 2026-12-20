package com.example.sd_24_striker_be.service.bill;

import com.example.sd_24_striker_be.dto.sell.request.PaymentRequest;
import com.example.sd_24_striker_be.dto.sell.response.PaymentResponse;
import com.example.sd_24_striker_be.modal.bill.HoaDon;
import com.example.sd_24_striker_be.repository.bill.HoaDonRepository;
import com.example.sd_24_striker_be.service.bill.impl.HoaDonServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HoaDonServiceGuestPhoneTest {

    @Mock
    private HoaDonRepository hoaDonRepository;

    @InjectMocks
    private HoaDonServiceImpl hoaDonService;

    @Test
    void posPaymentRequiresAValidContactPhone() {
        HoaDon invoice = HoaDon.builder()
                .id(78)
                .trangThai((short) 0)
                .tenKhachHang("Khách lẻ")
                .soDienThoaiKhachHang(null)
                .build();
        when(hoaDonRepository.findById(78)).thenReturn(Optional.of(invoice));

        PaymentResponse response = hoaDonService.processPayment(PaymentRequest.builder()
                .hoaDonId(78)
                .phuongThucThanhToan("Tiền mặt")
                .build());

        assertFalse(response.isSuccess());
        assertTrue(response.getMessage().contains("Số điện thoại không được để trống"));
    }
}
