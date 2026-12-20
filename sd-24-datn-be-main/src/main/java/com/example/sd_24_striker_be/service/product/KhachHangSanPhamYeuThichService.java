package com.example.sd_24_striker_be.service.product;

import com.example.sd_24_striker_be.modal.account.KhachHang;
import com.example.sd_24_striker_be.modal.product.KhachHangSanPhamYeuThich;
import com.example.sd_24_striker_be.modal.product.SanPham;
import com.example.sd_24_striker_be.repository.account.KhachHang.KhachHangRepository;
import com.example.sd_24_striker_be.repository.product.KhachHangSanPhamYeuThichRepository;
import com.example.sd_24_striker_be.repository.product.SanPhamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class KhachHangSanPhamYeuThichService {
    private final KhachHangRepository khachHangRepository;
    private final SanPhamRepository sanPhamRepository;
    private final KhachHangSanPhamYeuThichRepository favoritesRepository;

    @Transactional(readOnly = true)
    public List<Integer> getFavoriteProductIds(Integer accountId) {
        KhachHang customer = findCustomer(accountId);
        return favoritesRepository.findFavoriteProductIds(customer.getId());
    }

    public List<Integer> addFavorite(Integer accountId, Integer productId) {
        if (productId == null) throw new IllegalArgumentException("Thiếu mã sản phẩm");
        KhachHang customer = findCustomer(accountId);
        SanPham product = sanPhamRepository.findById(productId)
                .filter(p -> !Boolean.TRUE.equals(p.getDeleted()))
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không tồn tại hoặc đã ngừng kinh doanh"));

        if (favoritesRepository.findByKhachHang_IdAndSanPham_Id(customer.getId(), productId).isEmpty()) {
            favoritesRepository.save(KhachHangSanPhamYeuThich.builder()
                    .khachHang(customer)
                    .sanPham(product)
                    .createdAt(Instant.now())
                    .build());
        }
        return favoritesRepository.findFavoriteProductIds(customer.getId());
    }

    public List<Integer> removeFavorite(Integer accountId, Integer productId) {
        KhachHang customer = findCustomer(accountId);
        favoritesRepository.findByKhachHang_IdAndSanPham_Id(customer.getId(), productId)
                .ifPresent(favoritesRepository::delete);
        return favoritesRepository.findFavoriteProductIds(customer.getId());
    }

    private KhachHang findCustomer(Integer accountId) {
        return khachHangRepository.findByTaiKhoanId(accountId)
                // Trong bảng khách hàng hiện hành, deleted=true (hoặc null) biểu thị đang hoạt động.
                .filter(customer -> customer.getDeleted() == null || Boolean.TRUE.equals(customer.getDeleted()))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy hồ sơ khách hàng"));
    }
}
