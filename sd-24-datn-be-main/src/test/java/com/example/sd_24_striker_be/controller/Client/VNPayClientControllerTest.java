package com.example.sd_24_striker_be.controller.Client;

import com.example.sd_24_striker_be.config.VNPayConfig;
import com.example.sd_24_striker_be.dto.bill.response.HoaDonDetailResponse;
import com.example.sd_24_striker_be.modal.bill.HoaDon;
import com.example.sd_24_striker_be.repository.bill.HoaDonRepository;
import com.example.sd_24_striker_be.repository.sell.HinhThucThanhToanRepository;
import com.example.sd_24_striker_be.service.VNPayService;
import com.example.sd_24_striker_be.service.sale.Client.impl.BanHangClientService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.view.RedirectView;
import jakarta.servlet.http.HttpServletRequest;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyString;

@ExtendWith(MockitoExtension.class)
class VNPayClientControllerTest {

    @Mock
    private VNPayService vnPayService;
    @Mock
    private VNPayConfig vnPayConfig;
    @Mock
    private BanHangClientService banHangClientService;
    @Mock
    private HoaDonRepository hoaDonRepository;
    @Mock
    private HinhThucThanhToanRepository hinhThucThanhToanRepository;

    @InjectMocks
    private VNPayClientController controller;

    @Test
    void paymentAmountMustMatchInvoiceTotalExactly() {
        assertTrue(VNPayClientController.paymentAmountMatches(new BigDecimal("505100.00"), "50510000"));
        assertFalse(VNPayClientController.paymentAmountMatches(new BigDecimal("505100.00"), "50509900"));
        assertFalse(VNPayClientController.paymentAmountMatches(new BigDecimal("505100.00"), "invalid"));
        assertFalse(VNPayClientController.paymentAmountMatches(null, "50510000"));
    }

    @Test
    void missingInvoiceIsNotReportedAsSuccessfulPayment() {
        when(hoaDonRepository.findById(99)).thenReturn(Optional.empty());

        ResponseEntity<?> response = controller.getPaymentStatus(99);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("not_found", body(response).get("status"));
        verifyNoInteractions(hinhThucThanhToanRepository);
    }

    @Test
    void pendingInvoiceRemainsPending() {
        HoaDon invoice = invoice((short) 0, "120000");
        when(hoaDonRepository.findById(7)).thenReturn(Optional.of(invoice));

        ResponseEntity<?> response = controller.getPaymentStatus(7);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("pending", body(response).get("status"));
        verifyNoInteractions(hinhThucThanhToanRepository);
    }

    @Test
    void completedInvoiceNeedsMatchingVNPayRecord() {
        HoaDon invoice = invoice((short) 1, "120000");
        when(hoaDonRepository.findById(7)).thenReturn(Optional.of(invoice));
        when(hinhThucThanhToanRepository.existsSuccessfulVNPayPayment(7, new BigDecimal("120000")))
                .thenReturn(true);

        ResponseEntity<?> response = controller.getPaymentStatus(7);

        assertEquals("success", body(response).get("status"));
    }

    @Test
    void lookupFailureIsReportedAsErrorNeverSuccess() {
        when(hoaDonRepository.findById(7)).thenThrow(new RuntimeException("database unavailable"));

        ResponseEntity<?> response = controller.getPaymentStatus(7);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("error", body(response).get("status"));
    }

    @Test
    void signedSuccessfulReturnFinalizesViaVerifiedPaymentPath() throws Exception {
        String secret = "unit-test-vnpay-secret";
        ReflectionTestUtils.setField(vnPayConfig, "vnp_HashSecret", secret);
        ReflectionTestUtils.setField(controller, "clientFrontendUrl", "http://localhost:3000");

        Map<String, String> params = new HashMap<>();
        params.put("vnp_Amount", "12000000");
        params.put("vnp_Command", "pay");
        params.put("vnp_CreateDate", "20261203010000");
        params.put("vnp_CurrCode", "VND");
        params.put("vnp_OrderInfo", "Thanh toan don hang 7");
        params.put("vnp_OrderType", "250000");
        params.put("vnp_ResponseCode", "00");
        params.put("vnp_TmnCode", "TESTCODE");
        params.put("vnp_TransactionNo", "12345678");
        params.put("vnp_TransactionStatus", "00");
        params.put("vnp_TxnRef", "7_1796263200000");
        params.put("vnp_Version", "2.1.0");
        params.put("vnp_SecureHashType", "HMAC-SHA512");
        params.put("vnp_SecureHash", sign(params, secret));

        HttpServletRequest request = org.mockito.Mockito.mock(HttpServletRequest.class);
        when(request.getParameterNames()).thenReturn(Collections.enumeration(params.keySet()));
        when(request.getParameter(anyString())).thenAnswer(invocation -> params.get(invocation.getArgument(0)));

        HoaDon invoice = invoice((short) 0, "120000");
        when(hoaDonRepository.findById(7)).thenReturn(Optional.of(invoice));
        HoaDonDetailResponse orderDetails = new HoaDonDetailResponse();
        orderDetails.setMaHoaDon("HD000007");
        when(banHangClientService.getOrderDetails(7)).thenReturn(orderDetails);

        RedirectView redirect = controller.vnPayReturn(request);

        assertTrue(redirect.getUrl().contains("/orders?orderCode=HD000007"));
        verify(banHangClientService).confirmVnPayPayment(7, new BigDecimal("120000"));
    }

    private static String sign(Map<String, String> params, String secret) throws Exception {
        List<String> names = new ArrayList<>(params.keySet());
        names.remove("vnp_SecureHashType");
        names.remove("vnp_SecureHash");
        Collections.sort(names);
        StringBuilder data = new StringBuilder();
        for (String name : names) {
            if (data.length() > 0) data.append('&');
            data.append(name).append('=')
                    .append(URLEncoder.encode(params.get(name), StandardCharsets.UTF_8.toString()));
        }
        return VNPayConfig.hmacSHA512(secret, data.toString());
    }

    private static HoaDon invoice(short status, String total) {
        HoaDon invoice = new HoaDon();
        invoice.setTrangThai(status);
        invoice.setTongTienSauGiam(new BigDecimal(total));
        return invoice;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> body(ResponseEntity<?> response) {
        return (Map<String, Object>) response.getBody();
    }
}
