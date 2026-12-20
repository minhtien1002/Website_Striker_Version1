package com.example.sd_24_striker_be.modal.bill;

import com.example.sd_24_striker_be.modal.account.NhanVien;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Nationalized;

import java.sql.Timestamp;

@Getter
@Setter
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "phieu_doi_tra_lich_su")
public class PhieuDoiTraLichSu {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_phieu_doi_tra", nullable = false)
    private PhieuDoiTra phieuDoiTra;

    @Column(name = "trang_thai_cu", length = 12)
    private String trangThaiCu;

    @Column(name = "trang_thai_moi", nullable = false, length = 12)
    private String trangThaiMoi;

    @Nationalized
    @Column(name = "hanh_dong", nullable = false, length = 80)
    private String hanhDong;

    @Nationalized
    @Column(name = "noi_dung_khach_hang", length = 1000)
    private String noiDungKhachHang;

    @Column(name = "tac_nhan", nullable = false, length = 12)
    private String tacNhan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_nhan_vien")
    private NhanVien nhanVien;

    @Column(name = "thoi_gian", nullable = false)
    private Timestamp thoiGian;
}
