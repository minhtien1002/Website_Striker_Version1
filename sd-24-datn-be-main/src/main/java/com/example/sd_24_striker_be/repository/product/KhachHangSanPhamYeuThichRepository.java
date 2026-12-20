package com.example.sd_24_striker_be.repository.product;

import com.example.sd_24_striker_be.modal.product.KhachHangSanPhamYeuThich;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface KhachHangSanPhamYeuThichRepository extends JpaRepository<KhachHangSanPhamYeuThich, Integer> {
    @Query("SELECT f.sanPham.id FROM KhachHangSanPhamYeuThich f " +
            "WHERE f.khachHang.id = :customerId AND COALESCE(f.sanPham.deleted, false) = false " +
            "ORDER BY f.createdAt DESC")
    List<Integer> findFavoriteProductIds(@Param("customerId") Integer customerId);

    Optional<KhachHangSanPhamYeuThich> findByKhachHang_IdAndSanPham_Id(Integer customerId, Integer productId);
}
