package com.example.sd_24_striker_be.repository.product;

import com.example.sd_24_striker_be.modal.product.ChiTietSanPham;
import com.example.sd_24_striker_be.modal.bill.HoaDon;
import com.example.sd_24_striker_be.dto.sell.request.AddToCartRequest;
import com.example.sd_24_striker_be.dto.sell.request.PaymentRequest;
import com.example.sd_24_striker_be.dto.bill.request.UpdateCustomerRequest;
import com.example.sd_24_striker_be.dto.sell.response.PaymentResponse;
import com.example.sd_24_striker_be.service.bill.HoaDonService;
import com.example.sd_24_striker_be.service.sell.GioHangService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class ChiTietSanPhamStockTest {
    @Autowired
    private ChiTietSanPhamRepository repository;

    @Autowired
    private HoaDonService hoaDonService;

    @Autowired
    private GioHangService gioHangService;

    @Autowired
    private EntityManager entityManager;

    @Test
    @Transactional // The existing database must be unchanged after this test.
    void cannotDeductMoreThanAvailableStock() {
        ChiTietSanPham variant = repository.findAll(PageRequest.of(0, 1000)).getContent().stream()
                .filter(item -> item.getSoLuongTonKho() != null && item.getSoLuongTonKho() > 0)
                .findFirst().orElseThrow();
        int originalStock = variant.getSoLuongTonKho();
        assertTrue(originalStock >= 0);

        assertEquals(1, repository.deductStockIfAvailable(variant.getId(), originalStock));
        assertEquals(0, repository.deductStockIfAvailable(variant.getId(), 1));
    }

    @Test
    @Transactional // Invoice, cart, stock and sale count all roll back after the assertion.
    void posPaymentDoesNotDeductReservedStockTwice() {
        ChiTietSanPham variant = repository.findAll(PageRequest.of(0, 1000)).getContent().stream()
                .filter(item -> item.getSoLuongTonKho() != null && item.getSoLuongTonKho() > 0)
                .findFirst().orElseThrow();
        int originalStock = variant.getSoLuongTonKho();
        int originalSold = variant.getSoLuongDaBan() == null ? 0 : variant.getSoLuongDaBan();

        HoaDon invoice = hoaDonService.createPendingInvoice(null);
        var cartLine = gioHangService.addProductToCart(invoice.getId(), AddToCartRequest.builder()
                .idChiTietSanPham(variant.getId()).soLuong(1).build());
        hoaDonService.updatePendingInvoiceCustomer(invoice.getId(), new UpdateCustomerRequest(
                null, "Khách lẻ", "0912345678", null, null));
        entityManager.refresh(variant);
        assertEquals(originalStock - 1, variant.getSoLuongTonKho());

        PaymentResponse response = hoaDonService.processPayment(PaymentRequest.builder()
                .hoaDonId(invoice.getId()).nhanVienId(1).phuongThucThanhToan("Tiền mặt")
                .tongTien(cartLine.getGia()).tongTienSauGiam(cartLine.getGia()).build());
        assertTrue(response.isSuccess(), response.getMessage());
        entityManager.refresh(variant);
        assertEquals(originalStock - 1, variant.getSoLuongTonKho());
        assertEquals(originalSold + 1, variant.getSoLuongDaBan());
    }
}
