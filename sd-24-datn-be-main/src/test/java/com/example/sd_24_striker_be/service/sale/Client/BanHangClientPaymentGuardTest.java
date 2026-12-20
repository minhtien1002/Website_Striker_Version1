package com.example.sd_24_striker_be.service.sale.Client;

import com.example.sd_24_striker_be.dto.sell.request.ClientPaymentRequest;
import com.example.sd_24_striker_be.service.sale.Client.impl.BanHangClientServiceImpl;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class BanHangClientPaymentGuardTest {

    @Test
    void regularCheckoutCannotPretendVnPayWasVerified() {
        BanHangClientServiceImpl service = new BanHangClientServiceImpl();
        ClientPaymentRequest request = ClientPaymentRequest.builder()
                .phuongThucThanhToan("VNPAY")
                .build();

        assertThrows(SecurityException.class, () -> service.thanhToan(85, request, null));
    }
}
