package com.example.sd_24_striker_be.modal.bill;

import com.example.sd_24_striker_be.modal.account.NhanVien;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Nationalized;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "phieu_doi_tra")
public class PhieuDoiTra {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_hoa_don", nullable = false)
    private HoaDon hoaDon;

    @Column(name = "nguon_tao", nullable = false, length = 10)
    private String nguonTao;

    @Column(name = "loai_yeu_cau", nullable = false, length = 12)
    private String loaiYeuCau;

    @Column(name = "trang_thai", nullable = false, length = 12)
    @Builder.Default
    private String trangThai = "CHO_DUYET";

    @Nationalized
    @Column(name = "ly_do", nullable = false, length = 1000)
    private String lyDo;

    @Nationalized
    @Column(name = "ghi_chu_xu_ly", length = 1000)
    private String ghiChuXuLy;

    @Column(name = "tong_tien_hoan", nullable = false, precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal tongTienHoan = BigDecimal.ZERO;

    @Column(name = "tong_tien_thu_them", nullable = false, precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal tongTienThuThem = BigDecimal.ZERO;

    @Nationalized
    @Column(name = "phuong_thuc_hoan", length = 40)
    private String phuongThucHoan;

    @Nationalized
    @Column(name = "phuong_thuc_hoan_yeu_cau", length = 40)
    private String phuongThucHoanYeuCau;

    @Nationalized
    @Column(name = "huong_dan_ban_giao", length = 1000)
    private String huongDanBanGiao;

    @Nationalized
    @Column(name = "phuong_thuc_thu_them", length = 40)
    private String phuongThucThuThem;

    @Column(name = "da_xac_nhan_hoan_tien", nullable = false)
    @Builder.Default
    private Boolean daXacNhanHoanTien = false;

    @Column(name = "da_xac_nhan_thu_them", nullable = false)
    @Builder.Default
    private Boolean daXacNhanThuThem = false;

    @Column(name = "ton_kho_bien_the_da_giu", nullable = false)
    @Builder.Default
    private Boolean tonKhoBienTheDaGiu = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_nhan_vien_xu_ly")
    private NhanVien nhanVienXuLy;

    @Column(name = "ngay_tao", nullable = false)
    private Timestamp ngayTao;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private Timestamp ngayCapNhat;

    @Column(name = "ngay_hoan_tat")
    private Timestamp ngayHoanTat;

    @OneToMany(mappedBy = "phieuDoiTra", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PhieuDoiTraChiTiet> chiTiet = new ArrayList<>();

    @OneToMany(mappedBy = "phieuDoiTra", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<AnhDoiTra> anhMinhChung = new ArrayList<>();

    @OneToMany(mappedBy = "phieuDoiTra", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("thoiGian ASC, id ASC")
    @Builder.Default
    private List<PhieuDoiTraLichSu> lichSu = new ArrayList<>();
}
