package com.example.sd_24_striker_be.repository.sale.DotGiamGia;

import com.example.sd_24_striker_be.modal.sale.ChiTietDotGiamGia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ChiTietDotGiamGiaRepository extends JpaRepository<ChiTietDotGiamGia, Integer> {
    List<ChiTietDotGiamGia> findByIdDotGiamGia_IdAndDeletedFalse(Integer id);
    
    @Query("SELECT ctdgg FROM ChiTietDotGiamGia ctdgg " +
           "JOIN ctdgg.idDotGiamGia dgg " +
           "WHERE ctdgg.idChiTietSp.id = :productDetailId " +
           "AND ctdgg.deleted = false " +
           "AND dgg.deleted = false " +
           "AND dgg.trangThai = true " +
           "AND dgg.ngayBatDau <= :today " +
           "AND dgg.ngayKetThuc >= :today")
    List<ChiTietDotGiamGia> findActiveDiscountsByProductDetail(
            @Param("productDetailId") Integer productDetailId,
            @Param("today") LocalDate today);
}
