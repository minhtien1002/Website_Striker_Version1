package com.example.sd_24_striker_be.modal.bill;

import jakarta.persistence.*;
import lombok.*;

import java.sql.Timestamp;

@Getter
@Setter
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "anh_doi_tra")
public class AnhDoiTra {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_phieu_doi_tra", nullable = false)
    private PhieuDoiTra phieuDoiTra;

    @Column(name = "duong_dan", nullable = false, length = 1000)
    private String duongDan;

    @Column(name = "ngay_tao", nullable = false)
    private Timestamp ngayTao;
}
