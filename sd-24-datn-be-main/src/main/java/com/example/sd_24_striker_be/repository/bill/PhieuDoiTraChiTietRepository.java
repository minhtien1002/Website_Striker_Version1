package com.example.sd_24_striker_be.repository.bill;

import com.example.sd_24_striker_be.modal.bill.PhieuDoiTraChiTiet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface PhieuDoiTraChiTietRepository extends JpaRepository<PhieuDoiTraChiTiet, Integer> {
    List<PhieuDoiTraChiTiet> findByPhieuDoiTra_IdOrderById(Integer phieuDoiTraId);

    @Query("SELECT COALESCE(SUM(ct.soLuongTra), 0) FROM PhieuDoiTraChiTiet ct " +
           "WHERE ct.hoaDonChiTiet.id = :hoaDonChiTietId AND ct.phieuDoiTra.trangThai IN :statuses")
    Long sumReservedQuantity(@Param("hoaDonChiTietId") Integer hoaDonChiTietId,
                             @Param("statuses") Collection<String> statuses);
}
