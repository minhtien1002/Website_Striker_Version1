package com.example.sd_24_striker_be.repository.bill;

import com.example.sd_24_striker_be.modal.bill.PhieuDoiTra;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PhieuDoiTraRepository extends JpaRepository<PhieuDoiTra, Integer> {
    List<PhieuDoiTra> findAllByOrderByNgayTaoDesc(Pageable pageable);

    List<PhieuDoiTra> findByTrangThaiOrderByNgayTaoDesc(String trangThai, Pageable pageable);

    List<PhieuDoiTra> findByHoaDon_IdOrderByNgayTaoDesc(Integer hoaDonId);

    List<PhieuDoiTra> findByHoaDon_IdKhachHang_IdOrderByNgayTaoDesc(Integer khachHangId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PhieuDoiTra p WHERE p.id = :id")
    Optional<PhieuDoiTra> findByIdForUpdate(@Param("id") Integer id);

    @Query("SELECT COALESCE(SUM(p.tongTienHoan), 0) FROM PhieuDoiTra p " +
           "WHERE p.trangThai = 'HOAN_TAT' AND p.ngayHoanTat >= :start AND p.ngayHoanTat < :end")
    BigDecimal sumCompletedRefunds(@Param("start") Timestamp start, @Param("end") Timestamp end);
}
