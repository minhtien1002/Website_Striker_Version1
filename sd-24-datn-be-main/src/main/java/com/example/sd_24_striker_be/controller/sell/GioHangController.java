package com.example.sd_24_striker_be.controller.sell;

import com.example.sd_24_striker_be.dto.sell.request.AddToCartRequest;
import com.example.sd_24_striker_be.dto.sell.request.UpdateCartItemRequest;
import com.example.sd_24_striker_be.dto.sell.response.CartResponse;
import com.example.sd_24_striker_be.dto.sell.response.CartItemResponse;
import com.example.sd_24_striker_be.service.sell.GioHangService;
import com.example.sd_24_striker_be.modal.bill.HoaDon;
import com.example.sd_24_striker_be.repository.bill.HoaDonRepository;
import com.example.sd_24_striker_be.service.auth.StaffSessionService.StaffSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import jakarta.servlet.http.HttpServletRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/gio-hang")
@CrossOrigin(origins = "*")
public class GioHangController {

    @Autowired
    private GioHangService gioHangService;

    @Autowired
    private HoaDonRepository hoaDonRepository;

    /**
     * Get cart by invoice ID
     */
    @GetMapping("/hoa-don/{hoaDonId}")
    public ResponseEntity<?> getCartByInvoiceId(@PathVariable Integer hoaDonId, HttpServletRequest request) {
        requireDraftOwnership(hoaDonId, request);
        CartResponse cart = gioHangService.getOrCreateCartByInvoiceId(hoaDonId);
            return ResponseEntity.ok(cart);
    }

    /**
     * Add product to cart
     */
    @PostMapping("/hoa-don/{hoaDonId}/them-san-pham")
    public ResponseEntity<?> addProductToCart(
            @PathVariable Integer hoaDonId,
            @Valid @RequestBody AddToCartRequest request,
            HttpServletRequest httpRequest) {
        requireDraftOwnership(hoaDonId, httpRequest);
        CartItemResponse cartItem = gioHangService.addProductToCart(hoaDonId, request);
            return ResponseEntity.ok(cartItem);
    }

    /**
     * Update cart item quantity
     */
    @PutMapping("/hoa-don/{hoaDonId}/cap-nhat/{cartItemId}")
    public ResponseEntity<?> updateCartItem(
            @PathVariable Integer hoaDonId,
            @PathVariable Integer cartItemId,
            @Valid @RequestBody UpdateCartItemRequest request,
            HttpServletRequest httpRequest) {
        requireDraftOwnership(hoaDonId, httpRequest);
        CartItemResponse cartItem = gioHangService.updateCartItem(hoaDonId, cartItemId, request);
            return ResponseEntity.ok(cartItem);
    }

    /**
     * Remove item from cart
     */
    @DeleteMapping("/hoa-don/{hoaDonId}/xoa/{cartItemId}")
    public ResponseEntity<?> removeCartItem(
            @PathVariable Integer hoaDonId,
            @PathVariable Integer cartItemId,
            HttpServletRequest request) {
        requireDraftOwnership(hoaDonId, request);
        gioHangService.removeCartItem(hoaDonId, cartItemId);
            return ResponseEntity.ok().build();
    }

    /**
     * Clear all items from cart
     */
    @DeleteMapping("/hoa-don/{hoaDonId}/xoa-tat-ca")
    public ResponseEntity<?> clearCart(@PathVariable Integer hoaDonId, HttpServletRequest request) {
        requireDraftOwnership(hoaDonId, request);
        gioHangService.clearCart(hoaDonId);
            return ResponseEntity.ok().build();
    }

    private void requireDraftOwnership(Integer invoiceId, HttpServletRequest request) {
        StaffSession session = (StaffSession) request.getAttribute("staffSession");
        if (session == null || session.roleLevel() != 2) return;
        HoaDon invoice = hoaDonRepository.findById(invoiceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy hóa đơn chờ"));
        if (!Short.valueOf((short) 0).equals(invoice.getTrangThai()) || !Boolean.TRUE.equals(invoice.getDeleted())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Chỉ được thao tác trên hóa đơn chờ");
        }
        if (session.employeeId() == null || invoice.getIdNhanVien() == null
                || !session.employeeId().equals(invoice.getIdNhanVien().getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn chỉ được thao tác trên hóa đơn chờ do mình tạo");
        }
    }
}
