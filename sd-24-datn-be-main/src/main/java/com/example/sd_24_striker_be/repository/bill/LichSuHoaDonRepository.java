package com.example.sd_24_striker_be.repository.bill;

import com.example.sd_24_striker_be.modal.bill.LichSuHoaDon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LichSuHoaDonRepository extends JpaRepository<LichSuHoaDon, Integer> {
    java.util.List<LichSuHoaDon> findByIdHoaDon_IdOrderByThoiGianDesc(Integer hoaDonId);
}
