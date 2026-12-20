package com.example.sd_24_striker_be.modal.bill;

import com.example.sd_24_striker_be.modal.product.ChiTietSanPham;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "phieu_doi_tra_chi_tiet")
public class PhieuDoiTraChiTiet {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_phieu_doi_tra", nullable = false)
    private PhieuDoiTra phieuDoiTra;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_hoa_don_chi_tiet", nullable = false)
    private HoaDonChiTiet hoaDonChiTiet;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_ctsp_cu", nullable = false)
    private ChiTietSanPham ctspCu;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ctsp_moi")
    private ChiTietSanPham ctspMoi;

    @Column(name = "so_luong_tra", nullable = false)
    private Integer soLuongTra;

    /** Actual unit amount paid for the merchandise after its proportional product-voucher share. */
    @Column(name = "don_gia_hoan", nullable = false, precision = 18, scale = 2)
    private BigDecimal donGiaHoan;

    /** Locked-in replacement valuation at request time; no later promotion edit changes settlement. */
    @Column(name = "don_gia_hang_doi", nullable = false, precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal donGiaHangDoi = BigDecimal.ZERO;

    /** Null means an online parcel still needs physical inspection by staff. */
    @Column(name = "tinh_trang_hang", length = 12)
    private String tinhTrangHang;
}
