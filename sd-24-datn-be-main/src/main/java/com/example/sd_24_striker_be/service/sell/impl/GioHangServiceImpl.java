package com.example.sd_24_striker_be.service.sell.impl;

import com.example.sd_24_striker_be.dto.sell.request.AddToCartRequest;
import com.example.sd_24_striker_be.dto.sell.request.UpdateCartItemRequest;
import com.example.sd_24_striker_be.dto.sell.response.CartResponse;
import com.example.sd_24_striker_be.dto.sell.response.CartItemResponse;
import com.example.sd_24_striker_be.exception.ResourceNotFoundException;
import com.example.sd_24_striker_be.modal.bill.HoaDon;
import com.example.sd_24_striker_be.modal.product.ChiTietSanPham;
import com.example.sd_24_striker_be.modal.sell.GioHang;
import com.example.sd_24_striker_be.modal.sell.GioHangChiTiet;
import com.example.sd_24_striker_be.repository.bill.HoaDonRepository;
import com.example.sd_24_striker_be.repository.product.ChiTietSanPhamRepository;
import com.example.sd_24_striker_be.repository.sell.GioHangRepository;
import com.example.sd_24_striker_be.repository.sell.GioHangChiTietRepository;
import com.example.sd_24_striker_be.service.product.ChiTietSanPhamService;
import com.example.sd_24_striker_be.service.sell.GioHangService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
public class GioHangServiceImpl implements GioHangService {

    @Autowired
    private GioHangRepository gioHangRepository;

    @Autowired
    private GioHangChiTietRepository gioHangChiTietRepository;

    @Autowired
    private HoaDonRepository hoaDonRepository;

    @Autowired
    private ChiTietSanPhamRepository chiTietSanPhamRepository;

    @Autowired
    private ChiTietSanPhamService chiTietSanPhamService;

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public CartResponse getOrCreateCartByInvoiceId(Integer hoaDonId) {
        // Find existing cart or create new one
        Optional<GioHang> existingCart = gioHangRepository.findByHoaDonId(hoaDonId);
        
        if (existingCart.isPresent()) {
            return mapToCartResponse(existingCart.get());
        }
        
        // Create new cart
        HoaDon hoaDon = hoaDonRepository.findById(hoaDonId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hóa đơn với ID: " + hoaDonId));
        
        GioHang newCart = GioHang.builder()
            .idHoaDon(hoaDon)
            .idKhachHang(hoaDon.getIdKhachHang())
            .tongTien(BigDecimal.ZERO)
            .build();
        
        GioHang savedCart = gioHangRepository.save(newCart);
        return mapToCartResponse(savedCart);
    }

    @Override
    public CartItemResponse addProductToCart(Integer hoaDonId, AddToCartRequest request) {
        requirePendingInvoice(hoaDonId);
        // Get or create cart
        GioHang cart = gioHangRepository.findByHoaDonId(hoaDonId)
            .orElseGet(() -> {
                HoaDon hoaDon = hoaDonRepository.findById(hoaDonId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hóa đơn với ID: " + hoaDonId));
                
                GioHang newCart = GioHang.builder()
                    .idHoaDon(hoaDon)
                    .idKhachHang(hoaDon.getIdKhachHang())
                    .tongTien(BigDecimal.ZERO)
                    .build();
                
                return gioHangRepository.save(newCart);
            });

        // Get product details
        ChiTietSanPham chiTietSanPham = chiTietSanPhamRepository.findById(request.getIdChiTietSanPham())
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chi tiết sản phẩm với ID: " + request.getIdChiTietSanPham()));

        if (Boolean.TRUE.equals(chiTietSanPham.getDeleted())
                || (chiTietSanPham.getIdSanPham() != null && Boolean.TRUE.equals(chiTietSanPham.getIdSanPham().getDeleted()))) {
            throw new IllegalArgumentException("Sản phẩm này đã ngừng bán");
        }
        if (request.getSoLuong() == null || request.getSoLuong() < 1) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0");
        }

        // Giá lấy từ server (giá bán + đợt giảm giá đang chạy), KHÔNG dùng request.getGia()
        BigDecimal gia = chiTietSanPhamService.getEffectivePrice(chiTietSanPham);

        // Check if product already exists in cart
        Optional<GioHangChiTiet> existingItem = gioHangChiTietRepository
            .findByGioHangIdAndChiTietSpId(cart.getId(), request.getIdChiTietSanPham());

        GioHangChiTiet cartItem;
        if (existingItem.isPresent()) {
            // Update existing item
            cartItem = existingItem.get();
            int newQuantity = cartItem.getSoLuong() + request.getSoLuong();
            
            cartItem.setSoLuong(newQuantity);
            cartItem.setGia(gia);
        } else {
            // Create new cart item
            cartItem = GioHangChiTiet.builder()
                .idGioHang(cart)
                .idChiTietSp(chiTietSanPham)
                .soLuong(request.getSoLuong())
                .gia(gia)
                .build();
        }

        reserveStock(chiTietSanPham, request.getSoLuong());
        GioHangChiTiet savedItem = gioHangChiTietRepository.save(cartItem);
        
        // Update cart total
        updateCartTotal(cart.getId());
        
        return mapToCartItemResponse(savedItem);
    }

    @Override
    public CartItemResponse updateCartItem(Integer hoaDonId, Integer cartItemId, UpdateCartItemRequest request) {
        requirePendingInvoice(hoaDonId);
        // Verify cart exists for this invoice
        GioHang cart = gioHangRepository.findByHoaDonId(hoaDonId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giỏ hàng cho hóa đơn ID: " + hoaDonId));

        // Get cart item
        GioHangChiTiet cartItem = gioHangChiTietRepository.findById(cartItemId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm trong giỏ hàng với ID: " + cartItemId));

        // Verify item belongs to this cart
        if (!cartItem.getIdGioHang().getId().equals(cart.getId())) {
            throw new IllegalArgumentException("Sản phẩm không thuộc giỏ hàng này");
        }

        // Get product details
        ChiTietSanPham chiTietSanPham = cartItem.getIdChiTietSp();
        if (request.getSoLuong() == null || request.getSoLuong() < 1) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0. Muốn bỏ sản phẩm hãy dùng nút xóa khỏi giỏ hàng");
        }
        int newQuantity = request.getSoLuong();

        int delta = newQuantity - cartItem.getSoLuong();
        if (delta > 0) reserveStock(chiTietSanPham, delta);
        if (delta < 0) releaseStock(chiTietSanPham, -delta);

        // Update quantity
        cartItem.setSoLuong(newQuantity);
        GioHangChiTiet savedItem = gioHangChiTietRepository.save(cartItem);
        
        // Update cart total
        updateCartTotal(cart.getId());
        
        return mapToCartItemResponse(savedItem);
    }

    @Override
    public void removeCartItem(Integer hoaDonId, Integer cartItemId) {
        requirePendingInvoice(hoaDonId);
        // Verify cart exists for this invoice
        GioHang cart = gioHangRepository.findByHoaDonId(hoaDonId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giỏ hàng cho hóa đơn ID: " + hoaDonId));

        // Get cart item
        GioHangChiTiet cartItem = gioHangChiTietRepository.findById(cartItemId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm trong giỏ hàng với ID: " + cartItemId));

        // Verify item belongs to this cart
        if (!cartItem.getIdGioHang().getId().equals(cart.getId())) {
            throw new IllegalArgumentException("Sản phẩm không thuộc giỏ hàng này");
        }

        releaseStock(cartItem.getIdChiTietSp(), cartItem.getSoLuong());
        gioHangChiTietRepository.delete(cartItem);
        
        // Update cart total
        updateCartTotal(cart.getId());
    }

    @Override
    public void clearCart(Integer hoaDonId) {
        requirePendingInvoice(hoaDonId);
        GioHang cart = gioHangRepository.findByHoaDonId(hoaDonId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giỏ hàng cho hóa đơn ID: " + hoaDonId));

        for (GioHangChiTiet item : gioHangChiTietRepository.findByGioHangId(cart.getId())) {
            releaseStock(item.getIdChiTietSp(), item.getSoLuong());
        }
        gioHangChiTietRepository.deleteByGioHangId(cart.getId());
        
        // Reset cart total
        cart.setTongTien(BigDecimal.ZERO);
        gioHangRepository.save(cart);
    }

    @Override
    public CartResponse getCartByInvoiceId(Integer hoaDonId) {
        GioHang cart = gioHangRepository.findByHoaDonId(hoaDonId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giỏ hàng cho hóa đơn ID: " + hoaDonId));
        
        return mapToCartResponse(cart);
    }

    private void updateCartTotal(Integer cartId) {
        List<GioHangChiTiet> items = gioHangChiTietRepository.findByGioHangId(cartId);
        BigDecimal total = items.stream()
            .map(item -> item.getThanhTien())
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        GioHang cart = gioHangRepository.findById(cartId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giỏ hàng với ID: " + cartId));
        
        cart.setTongTien(total);
        gioHangRepository.save(cart);
    }

    private CartResponse mapToCartResponse(GioHang cart) {
        List<GioHangChiTiet> items = gioHangChiTietRepository.findByGioHangId(cart.getId());
        List<CartItemResponse> itemResponses = items.stream()
            .map(this::mapToCartItemResponse)
            .collect(Collectors.toList());
        BigDecimal currentTotal = itemResponses.stream()
            .map(CartItemResponse::getThanhTien)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        return CartResponse.builder()
            .id(cart.getId())
            .idKhachHang(cart.getIdKhachHang() != null ? cart.getIdKhachHang().getId() : null)
            .tenKhachHang(cart.getIdKhachHang() != null ? cart.getIdKhachHang().getTen() : null)
            .idHoaDon(cart.getIdHoaDon().getId())
            .maHoaDon(cart.getIdHoaDon().getMa())
            .tongTien(currentTotal)
            .createdAt(cart.getCreatedAt())
            .updatedAt(cart.getUpdatedAt())
            .items(itemResponses)
            .totalItems(items.size())
            .build();
    }

    private CartItemResponse mapToCartItemResponse(GioHangChiTiet item) {
        ChiTietSanPham chiTiet = item.getIdChiTietSp();
        BigDecimal currentPrice = chiTietSanPhamService.getEffectivePrice(chiTiet);

        // Per-variant image (chiTiet.idAnhSanPham) is optional and usually null;
        // fall back to the product's default image (idSanPham.idAnhSanPham) in that case.
        String urlAnh = chiTiet.getIdAnhSanPham() != null
            ? chiTiet.getIdAnhSanPham().getUrlAnh()
            : (chiTiet.getIdSanPham().getIdAnhSanPham() != null
                ? chiTiet.getIdSanPham().getIdAnhSanPham().getUrlAnh()
                : null);

        return CartItemResponse.builder()
            .id(item.getId())
            .idChiTietSanPham(chiTiet.getId())
            .maSanPham(chiTiet.getMa())
            .tenSanPham(chiTiet.getIdSanPham().getTenSanPham())
            .tenMauSac(chiTiet.getIdMauSac().getTenMauSac())
            .maSanPhamGoc(chiTiet.getIdSanPham().getMa())
            .tenKichCo(chiTiet.getIdKichCo().getTenKichCo())
            .tenThuongHieu(chiTiet.getIdSanPham().getIdThuongHieu().getTenThuongHieu())
            .tenDanhMuc(chiTiet.getIdSanPham().getIdDanhMuc().getTenDanhMuc())
            .urlAnhSanPham(urlAnh)
            .soLuong(item.getSoLuong())
            .gia(currentPrice)
            .thanhTien(currentPrice.multiply(BigDecimal.valueOf(item.getSoLuong())))
            .soLuongTonKho(chiTiet.getSoLuongTonKho() + item.getSoLuong())
            .createdAt(item.getCreatedAt())
            .build();
    }

    private void requirePendingInvoice(Integer hoaDonId) {
        HoaDon invoice = hoaDonRepository.findById(hoaDonId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hóa đơn với ID: " + hoaDonId));
        if (invoice.getTrangThai() == null || invoice.getTrangThai() != 0) {
            throw new IllegalArgumentException("Chỉ có thể sửa giỏ hàng của hóa đơn chờ");
        }
    }

    private void reserveStock(ChiTietSanPham variant, int quantity) {
        if (chiTietSanPhamRepository.reserveStockIfAvailable(variant.getId(), quantity) != 1) {
            throw new IllegalArgumentException("Không đủ hàng trong kho. Còn lại: " + variant.getSoLuongTonKho());
        }
        entityManager.refresh(variant);
    }

    private void releaseStock(ChiTietSanPham variant, int quantity) {
        if (chiTietSanPhamRepository.releaseReservedStock(variant.getId(), quantity) != 1) {
            throw new IllegalStateException("Không thể trả tồn kho cho biến thể " + variant.getId());
        }
        entityManager.refresh(variant);
    }

    @Override
    public void updateCartCustomer(Integer hoaDonId, Integer customerId) {
        // Find cart by invoice ID
        Optional<GioHang> cartOptional = gioHangRepository.findByHoaDonId(hoaDonId);
        
        if (cartOptional.isPresent()) {
            GioHang cart = cartOptional.get();
            
            // Get customer from invoice
            HoaDon hoaDon = hoaDonRepository.findById(hoaDonId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hóa đơn với ID: " + hoaDonId));
            
            // Update cart customer to match invoice customer
            cart.setIdKhachHang(hoaDon.getIdKhachHang());
            gioHangRepository.save(cart);
        }
    }
}
