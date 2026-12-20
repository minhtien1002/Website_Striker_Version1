package com.example.sd_24_striker_be.dto.sell.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CartItemResponse {
    
    private Integer id;
    private Integer idChiTietSanPham;
    private String maSanPham;
    private String tenSanPham;
    private String tenMauSac;
    /** Mã sản phẩm (cha), maSanPham là mã chi tiết sản phẩm. */
    private String maSanPhamGoc;
    private String tenKichCo;
    private String tenThuongHieu;
    private String tenDanhMuc;
    private String urlAnhSanPham;
    private Integer soLuong;
    private BigDecimal gia;
    /** Giá niêm yết hiện tại của biến thể, trước đợt giảm giá. */
    private BigDecimal giaBanGoc;
    /** Giá sau đợt giảm tốt nhất hiện hành, trước voucher tiền hàng. */
    private BigDecimal giaSauDotGiam;
    private String tenDotGiamGia;
    private BigDecimal thanhTien;
    private Integer soLuongTonKho;
    private LocalDateTime createdAt;
}
