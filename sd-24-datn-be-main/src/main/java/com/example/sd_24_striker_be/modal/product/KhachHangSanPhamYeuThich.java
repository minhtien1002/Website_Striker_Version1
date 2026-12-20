package com.example.sd_24_striker_be.modal.product;

import com.example.sd_24_striker_be.modal.account.KhachHang;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "khach_hang_san_pham_yeu_thich", uniqueConstraints = {
        @UniqueConstraint(name = "uk_kh_sp_yeu_thich", columnNames = {"id_khach_hang", "id_san_pham"})
})
public class KhachHangSanPhamYeuThich {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_khach_hang", nullable = false)
    private KhachHang khachHang;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_san_pham", nullable = false)
    private SanPham sanPham;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
