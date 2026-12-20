package com.example.sd_24_striker_be.service.bill;

import com.example.sd_24_striker_be.dto.returns.CreateReturnLineRequest;
import com.example.sd_24_striker_be.dto.returns.CreateReturnRequest;
import com.example.sd_24_striker_be.dto.returns.InspectionLineRequest;
import com.example.sd_24_striker_be.dto.returns.InspectionRequest;
import com.example.sd_24_striker_be.dto.returns.ReturnHandoffRequest;
import com.example.sd_24_striker_be.dto.returns.SettlementRequest;
import com.example.sd_24_striker_be.modal.bill.HoaDon;
import com.example.sd_24_striker_be.repository.bill.HoaDonRepository;
import com.example.sd_24_striker_be.repository.bill.LichSuHoaDonRepository;
import com.example.sd_24_striker_be.repository.product.ChiTietSanPhamRepository;
import com.example.sd_24_striker_be.service.bill.impl.PhieuDoiTraService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.junit.jupiter.api.Assumptions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class PhieuDoiTraFlowIntegrationTest {
    @Autowired private HoaDonRepository hoaDonRepository;
    @Autowired private LichSuHoaDonRepository lichSuHoaDonRepository;
    @Autowired private ChiTietSanPhamRepository chiTietSanPhamRepository;
    @Autowired private PhieuDoiTraService returnService;
    @PersistenceContext private EntityManager entityManager;

    @Test
    @Transactional // All changes to the demo invoice, ticket and stock roll back.
    void posReturnMovesThroughApprovalSettlementAndCompletion() {
        // The delivered demo database contains this completed POS invoice and one eligible item.
        HoaDon invoice = hoaDonRepository.findByMa("HD000028").orElseThrow();
        assertEquals(Short.valueOf((short) 5), invoice.getTrangThai());
        invoice.setNgayThanhToan(Timestamp.valueOf(LocalDateTime.now().minusHours(1)));
        hoaDonRepository.saveAndFlush(invoice);

        Map<String, Object> preview = returnService.previewByCode(invoice.getMa(), null);
        assertEquals(true, preview.get("duDieuKien"));
        @SuppressWarnings("unchecked")
        var items = (java.util.List<Map<String, Object>>) preview.get("sanPham");
        Map<String, Object> item = items.stream()
                .filter(value -> !Boolean.TRUE.equals(value.get("loaiTru")))
                .findFirst().orElseThrow();

        CreateReturnLineRequest line = new CreateReturnLineRequest();
        line.setHoaDonChiTietId((Integer) item.get("hoaDonChiTietId"));
        line.setSoLuong(1);
        line.setTinhTrangHang("DAT_CHUAN");
        CreateReturnRequest request = new CreateReturnRequest();
        request.setInvoiceCode(invoice.getMa());
        request.setLoaiYeuCau("TRA_HANG");
        request.setLyDo("Kiểm thử luồng trả hàng tại quầy");
        request.getChiTiet().add(line);

        Map<String, Object> created = returnService.createPos(request, 2);
        Integer ticketId = (Integer) created.get("id");
        assertEquals("CHO_DUYET", created.get("trangThai"));
        assertEquals(1, ((List<?>) created.get("lichSu")).size());
        assertEquals("DA_DUYET", returnService.approve(ticketId, 2).get("trangThai"));

        SettlementRequest settlement = new SettlementRequest();
        settlement.setDaXacNhanHoanTien(true);
        settlement.setDaXacNhanThuThem(true);
        settlement.setPhuongThucHoan("TIEN_MAT");
        returnService.recordSettlement(ticketId, settlement, 2);
        Map<String, Object> completed = returnService.complete(ticketId, 2, "Đã trả hàng");
        assertEquals("HOAN_TAT", completed.get("trangThai"));
        assertEquals(4, ((List<?>) completed.get("lichSu")).size());
        assertTrue(returnService.detail(ticketId).containsKey("chiTiet"));
    }

    @Test
    @Transactional // The customer ticket and stock update are rolled back after this test.
    void onlineReturnFlowRestoresAcceptedReturnedQuantityToStock() {
        HoaDon invoice = null;
        Integer accountId = null;
        Map<String, Object> preview = null;
        Map<String, Object> selectedItem = null;

        for (HoaDon candidate : hoaDonRepository.findAll()) {
            if (!Objects.equals(candidate.getTrangThai(), (short) 5)
                    || !List.of("online", "website", "web", "app").contains(String.valueOf(candidate.getLoaiDon()).trim().toLowerCase())
                    || candidate.getIdKhachHang() == null
                    || candidate.getIdKhachHang().getTaiKhoan() == null) continue;

            Integer candidateAccountId = candidate.getIdKhachHang().getTaiKhoan().getId();
            var completionEvent = lichSuHoaDonRepository
                    .findByIdHoaDon_IdOrderByThoiGianDesc(candidate.getId()).stream()
                    .filter(PhieuDoiTraFlowIntegrationTest::isCompletionEvent)
                    .findFirst().orElse(null);
            if (completionEvent == null) continue;

            // The integration test is transactional: make the existing completed online
            // order fall inside the 7-day window only for this test, then roll it back.
            completionEvent.setThoiGian(Timestamp.valueOf(LocalDateTime.now().minusMinutes(1)));
            lichSuHoaDonRepository.saveAndFlush(completionEvent);
            Map<String, Object> candidatePreview = returnService.previewByCode(candidate.getMa(), candidateAccountId);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> candidateItems = (List<Map<String, Object>>) candidatePreview.get("sanPham");
            Map<String, Object> line = candidateItems.stream()
                    .filter(item -> Boolean.TRUE.equals(candidatePreview.get("duDieuKien")))
                    .filter(item -> !Boolean.TRUE.equals(item.get("loaiTru")))
                    .filter(item -> ((Number) item.getOrDefault("soLuongConDuocTra", 0)).intValue() > 0)
                    .findFirst().orElse(null);
            if (line != null) {
                invoice = candidate;
                accountId = candidateAccountId;
                preview = candidatePreview;
                selectedItem = line;
                break;
            }
        }

        Assumptions.assumeTrue(invoice != null,
                "No eligible completed online invoice with an available apparel line exists in the local demo database.");
        assertTrue(Boolean.TRUE.equals(preview.get("duDieuKien")));

        Integer variantId = ((Number) selectedItem.get("ctspId")).intValue();
        int quantity = 1;
        int stockBefore = chiTietSanPhamRepository.findById(variantId).orElseThrow().getSoLuongTonKho();

        CreateReturnLineRequest line = new CreateReturnLineRequest();
        line.setHoaDonChiTietId(((Number) selectedItem.get("hoaDonChiTietId")).intValue());
        line.setSoLuong(quantity);
        CreateReturnRequest request = new CreateReturnRequest();
        request.setInvoiceCode(invoice.getMa());
        request.setLoaiYeuCau("TRA_HANG");
        request.setLyDo("Kiểm thử trực tuyến có hoàn sản phẩm đạt chuẩn");
        request.setPhuongThucHoanYeuCau("CHUYEN_KHOAN");
        request.setChiTiet(new ArrayList<>(List.of(line)));
        request.setAnhMinhChung(new ArrayList<>(List.of("/uploads/returns/integration-test-proof.jpg")));

        Map<String, Object> created = returnService.createOnline(invoice.getMa(), request, accountId);
        Integer ticketId = ((Number) created.get("id")).intValue();
        assertEquals("CHO_DUYET", created.get("trangThai"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> createdLines = (List<Map<String, Object>>) created.get("chiTiet");
        InspectionLineRequest inspectionLine = new InspectionLineRequest();
        inspectionLine.setId(((Number) createdLines.get(0).get("id")).intValue());
        inspectionLine.setTinhTrangHang("DAT_CHUAN");
        InspectionRequest inspection = new InspectionRequest();
        inspection.setChiTiet(new ArrayList<>(List.of(inspectionLine)));
        returnService.updateInspection(ticketId, inspection, 2);
        assertEquals("DA_DUYET", returnService.approve(ticketId, 2).get("trangThai"));

        ReturnHandoffRequest handoff = new ReturnHandoffRequest();
        handoff.setHuongDanBanGiao("Gửi sản phẩm về cửa hàng theo mã tiếp nhận kiểm thử.");
        returnService.updateHandoff(ticketId, handoff, 2);

        SettlementRequest settlement = new SettlementRequest();
        settlement.setDaXacNhanHoanTien(true);
        settlement.setDaXacNhanThuThem(true);
        settlement.setPhuongThucHoan("CHUYEN_KHOAN");
        returnService.recordSettlement(ticketId, settlement, 2);
        assertEquals("HOAN_TAT", returnService.complete(ticketId, 2, "Kiểm thử hoàn tất trực tuyến").get("trangThai"));

        entityManager.clear();
        int stockAfter = chiTietSanPhamRepository.findById(variantId).orElseThrow().getSoLuongTonKho();
        assertEquals(stockBefore + quantity, stockAfter, "The accepted returned quantity must be restored to inventory.");
    }

    private static boolean isCompletionEvent(com.example.sd_24_striker_be.modal.bill.LichSuHoaDon event) {
        String raw = String.valueOf(event.getHanhDong()) + " " + String.valueOf(event.getGhiChu());
        String normalized = Normalizer.normalize(raw, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replace('đ', 'd').replace('Đ', 'D')
                .toLowerCase(Locale.ROOT);
        return normalized.contains("hoan thanh") || normalized.contains("xac nhan da nhan hang");
    }
}
