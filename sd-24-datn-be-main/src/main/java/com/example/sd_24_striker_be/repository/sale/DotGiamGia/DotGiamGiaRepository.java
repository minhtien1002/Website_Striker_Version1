package com.example.sd_24_striker_be.repository.sale.DotGiamGia;

import com.example.sd_24_striker_be.modal.sale.DotGiamGia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;

public interface DotGiamGiaRepository extends JpaRepository<DotGiamGia, Integer> {
    @Modifying
    @Query("UPDATE DotGiamGia d SET d.trangThai = false " +
            "WHERE d.trangThai = true AND d.deleted = false AND d.ngayKetThuc < :today")
    int deactivateExpired(@Param("today") LocalDate today);
}
