package com.example.sd_24_striker_be.service.product;

import com.example.sd_24_striker_be.modal.product.ChiTietSanPham;
import com.example.sd_24_striker_be.modal.sale.ChiTietDotGiamGia;
import com.example.sd_24_striker_be.modal.sale.DotGiamGia;
import com.example.sd_24_striker_be.repository.sale.DotGiamGia.ChiTietDotGiamGiaRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class ChiTietSanPhamDiscountTest {
    @Test
    void overlappingCampaignsUseOnlyTheLowestPrice() {
        ChiTietDotGiamGiaRepository repository = mock(ChiTietDotGiamGiaRepository.class);
        ChiTietSanPhamService service = new ChiTietSanPhamService(null, null, repository, null, null);
        ChiTietSanPham product = new ChiTietSanPham();
        product.setId(7);
        product.setGiaBan(new BigDecimal("100000"));

        DotGiamGia percentage = campaign(1, "Giảm 20%", "PHAN_TRAM", "20", "15000");
        DotGiamGia fixed = campaign(2, "Giảm 30 nghìn", "SO_TIEN", "30000", null);
        when(repository.findActiveDiscountsByProductDetail(eq(7), any(LocalDate.class))).thenReturn(List.of(
                ChiTietDotGiamGia.builder().idDotGiamGia(percentage).build(),
                ChiTietDotGiamGia.builder().idDotGiamGia(fixed).build()));

        ChiTietSanPhamService.DiscountInfo result = service.getDiscountInfo(product);
        assertEquals(new BigDecimal("70000"), result.getDiscountedPrice());
        assertEquals("Giảm 30 nghìn", result.getCampaignName());
    }

    private DotGiamGia campaign(int id, String name, String type, String value, String cap) {
        return DotGiamGia.builder().id(id).tenDotGiamGia(name).loaiGiamGiaApDung(type)
                .giaTriGiamGia(new BigDecimal(value))
                .soTienGiamToiDa(cap == null ? null : new BigDecimal(cap))
                .trangThai(true).deleted(false)
                .ngayBatDau(LocalDate.now().minusDays(1))
                .ngayKetThuc(LocalDate.now().plusDays(1)).build();
    }
}
