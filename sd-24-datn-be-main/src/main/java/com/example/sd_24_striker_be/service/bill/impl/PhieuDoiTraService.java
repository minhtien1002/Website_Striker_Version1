package com.example.sd_24_striker_be.service.bill.impl;

import com.example.sd_24_striker_be.dto.returns.CreateReturnLineRequest;
import com.example.sd_24_striker_be.dto.returns.CreateReturnRequest;
import com.example.sd_24_striker_be.dto.returns.InspectionRequest;
import com.example.sd_24_striker_be.dto.returns.RequestReturnEvidenceRequest;
import com.example.sd_24_striker_be.dto.returns.ReturnHandoffRequest;
import com.example.sd_24_striker_be.dto.returns.SettlementRequest;
import com.example.sd_24_striker_be.dto.returns.SupplementReturnRequest;
import com.example.sd_24_striker_be.modal.account.KhachHang;
import com.example.sd_24_striker_be.modal.account.NhanVien;
import com.example.sd_24_striker_be.modal.bill.*;
import com.example.sd_24_striker_be.modal.product.ChiTietSanPham;
import com.example.sd_24_striker_be.modal.product.DanhMuc;
import com.example.sd_24_striker_be.repository.account.KhachHang.KhachHangRepository;
import com.example.sd_24_striker_be.repository.account.NhanVien.NhanVienRepository;
import com.example.sd_24_striker_be.repository.bill.*;
import com.example.sd_24_striker_be.repository.product.ChiTietSanPhamRepository;
import com.example.sd_24_striker_be.service.product.ChiTietSanPhamService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PhieuDoiTraService {
    private static final Set<String> GIU_SO_LUONG = Set.of("CHO_DUYET", "CAN_BO_SUNG", "DA_DUYET", "HOAN_TAT");
    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final HoaDonRepository hoaDonRepository;
    private final HoaDonChiTietRepository hoaDonChiTietRepository;
    private final LichSuHoaDonRepository lichSuHoaDonRepository;
    private final PhieuDoiTraRepository phieuDoiTraRepository;
    private final PhieuDoiTraChiTietRepository chiTietRepository;
    private final PhieuDoiTraLichSuRepository lichSuRepository;
    private final AnhDoiTraRepository anhRepository;
    private final ChiTietSanPhamRepository ctspRepository;
    private final KhachHangRepository khachHangRepository;
    private final NhanVienRepository nhanVienRepository;
    private final ChiTietSanPhamService ctspService;

    @Transactional(readOnly = true)
    public Map<String, Object> previewByCode(String invoiceCode, Integer customerAccountId) {
        HoaDon invoice = hoaDonRepository.findByMa(clean(invoiceCode))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy hóa đơn"));
        if (customerAccountId != null) requireCustomerOwns(invoice, customerAccountId);
        return buildPreview(invoice, customerAccountId != null);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getCustomerTickets(String invoiceCode, Integer customerAccountId) {
        HoaDon invoice = hoaDonRepository.findByMa(clean(invoiceCode))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy hóa đơn"));
        requireCustomerOwns(invoice, customerAccountId);
        return phieuDoiTraRepository.findByHoaDon_IdOrderByNgayTaoDesc(invoice.getId()).stream()
                .map(this::toCustomerMap).toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getCustomerTickets(Integer customerAccountId) {
        if (customerAccountId == null) throw new SecurityException("Vui lòng đăng nhập lại");
        KhachHang customer = khachHangRepository.findByTaiKhoan_Id(customerAccountId)
                .orElseThrow(() -> new SecurityException("Tài khoản không có hồ sơ khách hàng"));
        return phieuDoiTraRepository.findByHoaDon_IdKhachHang_IdOrderByNgayTaoDesc(customer.getId()).stream()
                .map(this::toCustomerMap).toList();
    }

    @Transactional
    public Map<String, Object> createOnline(String invoiceCode, CreateReturnRequest request, Integer accountId) {
        HoaDon invoice = hoaDonRepository.findByMa(clean(invoiceCode))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy hóa đơn"));
        requireCustomerOwns(invoice, accountId);
        if (!isOnline(invoice)) throw new IllegalArgumentException("Chỉ đơn hàng online mới được tạo yêu cầu trên website");
        return createTicket(invoice.getId(), request, "ONLINE", null);
    }

    @Transactional
    public Map<String, Object> createPos(CreateReturnRequest request, Integer employeeId) {
        if (employeeId == null) throw new IllegalArgumentException("Phiên nhân viên không có mã nhân viên");
        if (request == null || clean(request.getInvoiceCode()).isBlank()) throw new IllegalArgumentException("Vui lòng nhập hoặc quét mã hóa đơn");
        HoaDon invoice = hoaDonRepository.findByMa(clean(request.getInvoiceCode()))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy hóa đơn"));
        if (!isPos(invoice)) throw new IllegalArgumentException("Tạo phiếu tại quầy chỉ áp dụng cho hóa đơn POS");
        return createTicket(invoice.getId(), request, "POS", employeeId);
    }

    private Map<String, Object> createTicket(Integer invoiceId, CreateReturnRequest request, String source, Integer employeeId) {
        HoaDon invoice = hoaDonRepository.findByIdForUpdate(invoiceId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy hóa đơn"));
        Timestamp completedAt = requireEligibleInvoice(invoice);
        String type = normalizeType(request == null ? null : request.getLoaiYeuCau());
        String reason = clean(request == null ? null : request.getLyDo());
        if (reason.length() < 5 || reason.length() > 1000) throw new IllegalArgumentException("Lý do đổi/trả phải từ 5 đến 1000 ký tự");
        String requestedRefundMethod = clean(request.getPhuongThucHoanYeuCau()).toUpperCase(Locale.ROOT);
        if ("ONLINE".equals(source) && !validPaymentMethod(requestedRefundMethod))
            throw new IllegalArgumentException("Vui lòng chọn phương thức nhận tiền hoàn hợp lệ");
        if (request.getChiTiet() == null || request.getChiTiet().isEmpty()) throw new IllegalArgumentException("Vui lòng chọn ít nhất một sản phẩm");

        NhanVien employee = employeeId == null ? null : nhanVienRepository.findById(employeeId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy nhân viên xử lý"));
        List<HoaDonChiTiet> invoiceLines = hoaDonChiTietRepository.findByHoaDonId(invoiceId);
        Map<Integer, HoaDonChiTiet> linesById = invoiceLines.stream()
                .collect(Collectors.toMap(HoaDonChiTiet::getId, line -> line));
        Set<Integer> seenLineIds = new HashSet<>();
        BigDecimal oldMerchandiseTotal = invoiceLines.stream()
                .map(line -> amount(line.getGia()).multiply(BigDecimal.valueOf(line.getSoLuong() == null ? 0 : line.getSoLuong())))
                .reduce(ZERO, BigDecimal::add);
        BigDecimal productDiscount = amount(invoice.getTienGiamHangDaApDung()).min(oldMerchandiseTotal);

        PhieuDoiTra ticket = PhieuDoiTra.builder()
                .hoaDon(invoice).nguonTao(source).loaiYeuCau(type).trangThai("CHO_DUYET")
                .phuongThucHoanYeuCau("ONLINE".equals(source) ? requestedRefundMethod : null)
                .lyDo(reason).tongTienHoan(ZERO).tongTienThuThem(ZERO)
                .daXacNhanHoanTien(false).daXacNhanThuThem(false)
                .nhanVienXuLy(employee).ngayTao(now()).ngayCapNhat(now())
                .build();

        BigDecimal returnedValue = ZERO;
        BigDecimal replacementValue = ZERO;
        for (CreateReturnLineRequest input : request.getChiTiet()) {
            if (input == null || input.getHoaDonChiTietId() == null || !seenLineIds.add(input.getHoaDonChiTietId()))
                throw new IllegalArgumentException("Sản phẩm hóa đơn bị thiếu hoặc được chọn lặp lại");
            HoaDonChiTiet invoiceLine = linesById.get(input.getHoaDonChiTietId());
            if (invoiceLine == null || Boolean.TRUE.equals(invoiceLine.getDeleted())) throw new IllegalArgumentException("Sản phẩm không thuộc hóa đơn này");
            int quantity = input.getSoLuong() == null ? 0 : input.getSoLuong();
            if (quantity <= 0) throw new IllegalArgumentException("Số lượng đổi/trả phải lớn hơn 0");
            if (isExcluded(invoiceLine.getIdChiTietSp())) throw new IllegalArgumentException("Không áp dụng đổi/trả cho đồ bơi và phụ kiện");
            long alreadyReserved = Optional.ofNullable(chiTietRepository.sumReservedQuantity(invoiceLine.getId(), GIU_SO_LUONG)).orElse(0L);
            int returnable = Math.max(0, (invoiceLine.getSoLuong() == null ? 0 : invoiceLine.getSoLuong()) - Math.toIntExact(alreadyReserved));
            if (quantity > returnable) throw new IllegalArgumentException("Số lượng trả vượt quá số lượng còn được đổi/trả của " + productName(invoiceLine.getIdChiTietSp()));

            ChiTietSanPham oldVariant = invoiceLine.getIdChiTietSp();
            ChiTietSanPham newVariant = null;
            BigDecimal replacementUnitPrice = ZERO;
            if ("DOI_HANG".equals(type)) {
                if (input.getCtspMoiId() == null) throw new IllegalArgumentException("Vui lòng chọn màu/size mới cho sản phẩm đổi");
                newVariant = ctspRepository.findById(input.getCtspMoiId())
                        .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy biến thể sản phẩm đổi"));
                if (newVariant.getIdSanPham() == null || oldVariant.getIdSanPham() == null
                        || !Objects.equals(newVariant.getIdSanPham().getId(), oldVariant.getIdSanPham().getId()))
                    throw new IllegalArgumentException("Chỉ được đổi màu/size cùng một sản phẩm");
                if (Objects.equals(newVariant.getId(), oldVariant.getId())) throw new IllegalArgumentException("Biến thể đổi phải khác biến thể đã mua");
                if (Boolean.TRUE.equals(newVariant.getDeleted())) throw new IllegalArgumentException("Biến thể đổi đã ngừng kinh doanh");
                if (newVariant.getSoLuongTonKho() == null || newVariant.getSoLuongTonKho() < quantity)
                    throw new IllegalArgumentException("Tồn kho biến thể đổi không đủ số lượng yêu cầu");
                replacementUnitPrice = amount(ctspService.getEffectivePrice(newVariant));
            } else if (input.getCtspMoiId() != null) {
                throw new IllegalArgumentException("Phiếu trả hàng không được chọn biến thể đổi");
            }

            String condition = normalizeCondition(input.getTinhTrangHang());
            if ("POS".equals(source) && condition == null) throw new IllegalArgumentException("Nhân viên cần ghi nhận tình trạng từng món tại quầy");
            BigDecimal refundUnit = actualUnitPaid(invoiceLine, oldMerchandiseTotal, productDiscount);
            ticket.getChiTiet().add(PhieuDoiTraChiTiet.builder()
                    .phieuDoiTra(ticket).hoaDonChiTiet(invoiceLine).ctspCu(oldVariant).ctspMoi(newVariant)
                    .soLuongTra(quantity).donGiaHoan(refundUnit).donGiaHangDoi(replacementUnitPrice)
                    .tinhTrangHang(condition).build());
            returnedValue = returnedValue.add(refundUnit.multiply(BigDecimal.valueOf(quantity)));
            replacementValue = replacementValue.add(replacementUnitPrice.multiply(BigDecimal.valueOf(quantity)));
        }

        if ("DOI_HANG".equals(type)) {
            ticket.setTongTienHoan(returnedValue.subtract(replacementValue).max(ZERO));
            ticket.setTongTienThuThem(replacementValue.subtract(returnedValue).max(ZERO));
        } else {
            ticket.setTongTienHoan(returnedValue);
            ticket.setTongTienThuThem(ZERO);
        }
        ticket.setDaXacNhanHoanTien(ticket.getTongTienHoan().signum() == 0);
        ticket.setDaXacNhanThuThem(ticket.getTongTienThuThem().signum() == 0);

        for (String proof : request.getAnhMinhChung() == null ? List.<String>of() : request.getAnhMinhChung()) {
            String safePath = clean(proof);
            if (!safePath.startsWith("/uploads/returns/")) throw new IllegalArgumentException("Ảnh minh chứng không hợp lệ");
            ticket.getAnhMinhChung().add(AnhDoiTra.builder().phieuDoiTra(ticket).duongDan(safePath).ngayTao(now()).build());
        }
        if ("ONLINE".equals(source) && ticket.getAnhMinhChung().size() > 5) throw new IllegalArgumentException("Mỗi yêu cầu được gửi tối đa 5 ảnh");
        if ("ONLINE".equals(source) && ticket.getAnhMinhChung().isEmpty()) throw new IllegalArgumentException("Vui lòng tải lên ít nhất một ảnh minh chứng");

        PhieuDoiTra saved = phieuDoiTraRepository.save(ticket);
        appendHistory(saved, null, "CHO_DUYET", "TAO_YEU_CAU", "Yêu cầu đổi/trả đã được gửi và đang chờ cửa hàng kiểm tra.",
                "ONLINE".equals(source) ? "KHACH_HANG" : "NHAN_VIEN", employee);
        // The lock is deliberately held on the invoice row through this commit. It serializes
        // concurrent requests even when they target different invoice lines.
        return "ONLINE".equals(source) ? toCustomerMap(saved) : toMap(saved);
    }

    @Transactional
    public Map<String, Object> updateInspection(Integer id, InspectionRequest request, Integer employeeId) {
        if (request == null) throw new IllegalArgumentException("Thiếu thông tin kiểm tra hàng");
        PhieuDoiTra ticket = findTicketForUpdate(id);
        if (!"CHO_DUYET".equals(ticket.getTrangThai())) throw new IllegalArgumentException("Chỉ kiểm tra được phiếu đang chờ duyệt");
        for (var change : request.getChiTiet() == null ? List.<com.example.sd_24_striker_be.dto.returns.InspectionLineRequest>of() : request.getChiTiet()) {
            PhieuDoiTraChiTiet line = ticket.getChiTiet().stream().filter(x -> Objects.equals(x.getId(), change.getId())).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Dòng đổi/trả không thuộc phiếu này"));
            line.setTinhTrangHang(requireCondition(change.getTinhTrangHang()));
        }
        ticket.setGhiChuXuLy(validateNote(request.getGhiChu(), 1000, "Ghi chú kiểm tra"));
        ticket.setNhanVienXuLy(findEmployee(employeeId));
        ticket.setNgayCapNhat(now());
        appendHistory(ticket, ticket.getTrangThai(), ticket.getTrangThai(), "KIEM_TRA_HANG",
                "Cửa hàng đã ghi nhận kết quả kiểm tra hàng.", "NHAN_VIEN", ticket.getNhanVienXuLy());
        return toMap(phieuDoiTraRepository.save(ticket));
    }

    @Transactional
    public Map<String, Object> approve(Integer id, Integer employeeId) {
        PhieuDoiTra ticket = findTicketForUpdate(id);
        if (!"CHO_DUYET".equals(ticket.getTrangThai())) throw new IllegalArgumentException("Chỉ duyệt được phiếu đang chờ duyệt");
        if (ticket.getChiTiet().stream().anyMatch(line -> line.getTinhTrangHang() == null))
            throw new IllegalArgumentException("Cần kiểm tra tình trạng hàng trước khi duyệt");
        boolean replacementStockReserved = false;
        for (PhieuDoiTraChiTiet line : ticket.getChiTiet()) {
            if (line.getCtspMoi() != null) {
                if (ctspRepository.deductStockIfAvailable(line.getCtspMoi().getId(), line.getSoLuongTra()) != 1)
                    throw new IllegalArgumentException("Tồn kho biến thể đổi không còn đủ; vui lòng liên hệ khách để chọn phương án khác");
                replacementStockReserved = true;
            }
        }
        ticket.setTonKhoBienTheDaGiu(replacementStockReserved);
        String previousStatus = ticket.getTrangThai();
        ticket.setTrangThai("DA_DUYET");
        ticket.setNhanVienXuLy(findEmployee(employeeId));
        ticket.setNgayCapNhat(now());
        appendHistory(ticket, previousStatus, "DA_DUYET", "DUYET_YEU_CAU",
                "Cửa hàng đã duyệt yêu cầu. Vui lòng theo dõi hướng dẫn bàn giao và quyết toán bên dưới.", "NHAN_VIEN", ticket.getNhanVienXuLy());
        return toMap(phieuDoiTraRepository.save(ticket));
    }

    @Transactional
    public Map<String, Object> requestMoreEvidence(Integer id, RequestReturnEvidenceRequest request, Integer employeeId) {
        PhieuDoiTra ticket = findTicketForUpdate(id);
        if (!"CHO_DUYET".equals(ticket.getTrangThai())) throw new IllegalArgumentException("Chỉ yêu cầu bổ sung khi phiếu đang chờ duyệt");
        String message = clean(request == null ? null : request.getNoiDung());
        if (message.length() < 5 || message.length() > 1000) throw new IllegalArgumentException("Nội dung cần bổ sung phải từ 5 đến 1000 ký tự");
        String previousStatus = ticket.getTrangThai();
        ticket.setTrangThai("CAN_BO_SUNG");
        ticket.setNhanVienXuLy(findEmployee(employeeId));
        ticket.setNgayCapNhat(now());
        PhieuDoiTra saved = phieuDoiTraRepository.save(ticket);
        appendHistory(saved, previousStatus, "CAN_BO_SUNG", "YEU_CAU_BO_SUNG", message, "NHAN_VIEN", saved.getNhanVienXuLy());
        return toMap(saved);
    }

    @Transactional
    public Map<String, Object> supplementByCustomer(String invoiceCode, Integer id, Integer accountId, SupplementReturnRequest request) {
        PhieuDoiTra ticket = findTicketForUpdate(id);
        requireCustomerOwns(ticket.getHoaDon(), accountId);
        if (!Objects.equals(ticket.getHoaDon().getMa(), clean(invoiceCode))) throw new SecurityException("Phiếu không thuộc hóa đơn này");
        if (!"CAN_BO_SUNG".equals(ticket.getTrangThai())) throw new IllegalArgumentException("Phiếu hiện không chờ khách hàng bổ sung");
        String note = clean(request == null ? null : request.getGhiChu());
        List<String> proofs = request == null || request.getAnhMinhChung() == null ? List.of() : request.getAnhMinhChung();
        if (note.length() > 1000) throw new IllegalArgumentException("Ghi chú bổ sung không được vượt quá 1000 ký tự");
        if (note.length() < 5 && proofs.isEmpty()) throw new IllegalArgumentException("Hãy nhập ít nhất 5 ký tự hoặc tải lên ảnh bổ sung");
        if (ticket.getAnhMinhChung().size() + proofs.size() > 5) throw new IllegalArgumentException("Tổng số ảnh minh chứng của phiếu không được vượt quá 5");
        for (String proof : proofs) {
            String safePath = clean(proof);
            if (!safePath.startsWith("/uploads/returns/")) throw new IllegalArgumentException("Ảnh minh chứng không hợp lệ");
            ticket.getAnhMinhChung().add(AnhDoiTra.builder().phieuDoiTra(ticket).duongDan(safePath).ngayTao(now()).build());
        }
        String message = note.isBlank() ? "Khách hàng đã gửi ảnh minh chứng bổ sung." : "Khách hàng đã bổ sung thông tin: " + note;
        ticket.setTrangThai("CHO_DUYET");
        ticket.setNgayCapNhat(now());
        PhieuDoiTra saved = phieuDoiTraRepository.save(ticket);
        appendHistory(saved, "CAN_BO_SUNG", "CHO_DUYET", "KHACH_BO_SUNG", message, "KHACH_HANG", null);
        return toCustomerMap(saved);
    }

    @Transactional
    public Map<String, Object> updateHandoff(Integer id, ReturnHandoffRequest request, Integer employeeId) {
        PhieuDoiTra ticket = findTicketForUpdate(id);
        if (!"DA_DUYET".equals(ticket.getTrangThai())) throw new IllegalArgumentException("Chỉ cập nhật hướng dẫn bàn giao cho phiếu đã duyệt");
        String message = clean(request == null ? null : request.getHuongDanBanGiao());
        if (message.length() > 1000) throw new IllegalArgumentException("Hướng dẫn bàn giao không được vượt quá 1000 ký tự");
        if (message.isBlank()) throw new IllegalArgumentException("Nhập hướng dẫn bàn giao cho khách hàng");
        ticket.setHuongDanBanGiao(message);
        ticket.setNhanVienXuLy(findEmployee(employeeId));
        ticket.setNgayCapNhat(now());
        PhieuDoiTra saved = phieuDoiTraRepository.save(ticket);
        appendHistory(saved, "DA_DUYET", "DA_DUYET", "CAP_NHAT_BAN_GIAO", message, "NHAN_VIEN", saved.getNhanVienXuLy());
        return toMap(saved);
    }

    @Transactional
    public Map<String, Object> reject(Integer id, String reason, Integer employeeId) {
        PhieuDoiTra ticket = findTicketForUpdate(id);
        if (!Set.of("CHO_DUYET", "CAN_BO_SUNG").contains(ticket.getTrangThai())) throw new IllegalArgumentException("Không thể từ chối phiếu ở trạng thái hiện tại");
        if (clean(reason).length() < 5 || clean(reason).length() > 1000)
            throw new IllegalArgumentException("Lý do từ chối phải từ 5 đến 1000 ký tự");
        String previousStatus = ticket.getTrangThai();
        ticket.setTrangThai("TU_CHOI");
        ticket.setGhiChuXuLy(clean(reason));
        ticket.setNhanVienXuLy(findEmployee(employeeId));
        ticket.setNgayCapNhat(now());
        appendHistory(ticket, previousStatus, "TU_CHOI", "TU_CHOI_YEU_CAU", clean(reason), "NHAN_VIEN", ticket.getNhanVienXuLy());
        return toMap(phieuDoiTraRepository.save(ticket));
    }

    @Transactional
    public Map<String, Object> cancelByCustomer(Integer id, Integer accountId) {
        PhieuDoiTra ticket = findTicketForUpdate(id);
        requireCustomerOwns(ticket.getHoaDon(), accountId);
        if (!Set.of("CHO_DUYET", "CAN_BO_SUNG").contains(ticket.getTrangThai())) throw new IllegalArgumentException("Chỉ hủy được phiếu chưa được cửa hàng duyệt");
        String previousStatus = ticket.getTrangThai();
        ticket.setTrangThai("DA_HUY");
        ticket.setNgayCapNhat(now());
        appendHistory(ticket, previousStatus, "DA_HUY", "KHACH_HUY_YEU_CAU", "Khách hàng đã hủy yêu cầu.", "KHACH_HANG", null);
        return toCustomerMap(phieuDoiTraRepository.save(ticket));
    }

    @Transactional
    public Map<String, Object> recordSettlement(Integer id, SettlementRequest request, Integer employeeId) {
        if (request == null) throw new IllegalArgumentException("Thiếu thông tin xác nhận thanh toán");
        PhieuDoiTra ticket = findTicketForUpdate(id);
        if (!"DA_DUYET".equals(ticket.getTrangThai())) throw new IllegalArgumentException("Chỉ xác nhận tiền cho phiếu đã duyệt");
        boolean refundConfirmed = Boolean.TRUE.equals(request.getDaXacNhanHoanTien());
        boolean chargeConfirmed = Boolean.TRUE.equals(request.getDaXacNhanThuThem());
        if (ticket.getTongTienHoan().signum() > 0 && (!refundConfirmed || clean(request.getPhuongThucHoan()).isBlank()))
            throw new IllegalArgumentException("Cần xác nhận đã hoàn tiền và chọn phương thức hoàn");
        if (ticket.getTongTienThuThem().signum() > 0 && (!chargeConfirmed || clean(request.getPhuongThucThuThem()).isBlank()))
            throw new IllegalArgumentException("Cần xác nhận đã thu phần chênh lệch và chọn phương thức thu");
        if (ticket.getTongTienHoan().signum() > 0 && !validPaymentMethod(request.getPhuongThucHoan()))
            throw new IllegalArgumentException("Phương thức hoàn tiền không hợp lệ");
        if (ticket.getTongTienThuThem().signum() > 0 && !validPaymentMethod(request.getPhuongThucThuThem()))
            throw new IllegalArgumentException("Phương thức thu thêm không hợp lệ");
        ticket.setDaXacNhanHoanTien(refundConfirmed || ticket.getTongTienHoan().signum() == 0);
        ticket.setDaXacNhanThuThem(chargeConfirmed || ticket.getTongTienThuThem().signum() == 0);
        ticket.setPhuongThucHoan(ticket.getTongTienHoan().signum() > 0 ? clean(request.getPhuongThucHoan()) : null);
        ticket.setPhuongThucThuThem(ticket.getTongTienThuThem().signum() > 0 ? clean(request.getPhuongThucThuThem()) : null);
        if (!clean(request.getGhiChu()).isBlank()) ticket.setGhiChuXuLy(validateNote(request.getGhiChu(), 1000, "Ghi chú xử lý"));
        ticket.setNhanVienXuLy(findEmployee(employeeId));
        ticket.setNgayCapNhat(now());
        String settlementMessage = "Cửa hàng đã ghi nhận quyết toán" +
                (ticket.getTongTienHoan().signum() > 0 ? " hoàn " + ticket.getTongTienHoan() + "đ" : "") +
                (ticket.getTongTienThuThem().signum() > 0 ? " thu thêm " + ticket.getTongTienThuThem() + "đ" : "") +
                ". Đây là xác nhận của cửa hàng, không phải giao dịch tự động.";
        appendHistory(ticket, "DA_DUYET", "DA_DUYET", "GHI_NHAN_QUYET_TOAN", settlementMessage, "NHAN_VIEN", ticket.getNhanVienXuLy());
        return toMap(phieuDoiTraRepository.save(ticket));
    }

    @Transactional
    public Map<String, Object> complete(Integer id, Integer employeeId, String note) {
        String safeNote = validateNote(note, 400, "Ghi chú hoàn tất");
        PhieuDoiTra peek = phieuDoiTraRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu đổi/trả"));
        HoaDon invoice = hoaDonRepository.findByIdForUpdate(peek.getHoaDon().getId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy hóa đơn"));
        PhieuDoiTra ticket = phieuDoiTraRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu đổi/trả"));
        if (!"DA_DUYET".equals(ticket.getTrangThai())) throw new IllegalArgumentException("Chỉ hoàn tất phiếu đã duyệt");
        if ("ONLINE".equals(ticket.getNguonTao()) && clean(ticket.getHuongDanBanGiao()).isBlank())
            throw new IllegalArgumentException("Cần lưu hướng dẫn bàn giao cho khách hàng trước khi hoàn tất phiếu online");
        if (!Boolean.TRUE.equals(ticket.getDaXacNhanHoanTien())) throw new IllegalArgumentException("Cần xác nhận hoàn tiền trước khi hoàn tất");
        if (!Boolean.TRUE.equals(ticket.getDaXacNhanThuThem())) throw new IllegalArgumentException("Cần xác nhận thu tiền chênh lệch trước khi hoàn tất");
        if (ticket.getChiTiet().stream().anyMatch(line -> line.getTinhTrangHang() == null)) throw new IllegalArgumentException("Phiếu còn dòng hàng chưa kiểm tra");

        for (PhieuDoiTraChiTiet line : ticket.getChiTiet()) {
            int quantity = line.getSoLuongTra();
            if ("DAT_CHUAN".equals(line.getTinhTrangHang())) {
                ctspRepository.restoreStock(line.getCtspCu().getId(), quantity);
            }
            if (line.getCtspMoi() != null && !Boolean.TRUE.equals(ticket.getTonKhoBienTheDaGiu())
                    && ctspRepository.deductStockIfAvailable(line.getCtspMoi().getId(), quantity) != 1)
                throw new IllegalArgumentException("Tồn kho biến thể đổi không còn đủ; vui lòng chọn lại phương án đổi");
        }
        String previousStatus = ticket.getTrangThai();
        ticket.setTrangThai("HOAN_TAT");
        ticket.setNhanVienXuLy(findEmployee(employeeId));
        ticket.setNgayCapNhat(now());
        ticket.setNgayHoanTat(now());
        if (!safeNote.isBlank()) ticket.setGhiChuXuLy(safeNote);
        phieuDoiTraRepository.save(ticket);
        appendHistory(ticket, previousStatus, "HOAN_TAT", "HOAN_TAT_YEU_CAU",
                "Cửa hàng đã hoàn tất yêu cầu và cập nhật tồn kho theo kết quả kiểm tra." + (safeNote.isBlank() ? "" : " " + safeNote),
                "NHAN_VIEN", ticket.getNhanVienXuLy());

        LichSuHoaDon history = LichSuHoaDon.builder()
                .idHoaDon(invoice).idNhanVien(ticket.getNhanVienXuLy())
                .ma("LSHD_DT_" + UUID.randomUUID().toString().substring(0, 12))
                .hanhDong("Hoàn tất phiếu đổi/trả " + ticketCode(ticket.getId()))
                .ghiChu("Hoàn tiền " + ticket.getTongTienHoan() + "đ; thu thêm " + ticket.getTongTienThuThem() + "đ. " + safeNote)
                .thoiGian(now()).deleted(invoice.getTrangThai()).build();
        lichSuHoaDonRepository.save(history);
        return toMap(ticket);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(String status, int page, int size) {
        int safeSize = Math.min(100, Math.max(1, size));
        int safePage = Math.max(0, page);
        List<PhieuDoiTra> tickets = clean(status).isBlank()
                ? phieuDoiTraRepository.findAllByOrderByNgayTaoDesc(PageRequest.of(safePage, safeSize))
                : phieuDoiTraRepository.findByTrangThaiOrderByNgayTaoDesc(clean(status).toUpperCase(Locale.ROOT), PageRequest.of(safePage, safeSize));
        return tickets.stream().map(this::toMap).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> detail(Integer id) {
        return toMap(phieuDoiTraRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu đổi/trả")));
    }

    private PhieuDoiTra findTicketForUpdate(Integer id) {
        PhieuDoiTra peek = phieuDoiTraRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu đổi/trả"));
        hoaDonRepository.findByIdForUpdate(peek.getHoaDon().getId()).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy hóa đơn"));
        return phieuDoiTraRepository.findByIdForUpdate(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu đổi/trả"));
    }

    private NhanVien findEmployee(Integer employeeId) {
        if (employeeId == null) return null;
        return nhanVienRepository.findById(employeeId).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy nhân viên xử lý"));
    }

    private Timestamp requireEligibleInvoice(HoaDon invoice) {
        if (invoice.getTrangThai() == null || invoice.getTrangThai() != 5 || Boolean.TRUE.equals(invoice.getDeleted()))
            throw new IllegalArgumentException("Chỉ hóa đơn đã hoàn thành mới được đổi/trả");
        Timestamp completedAt;
        if (isPos(invoice)) completedAt = invoice.getNgayThanhToan();
        else completedAt = completionTimestamp(invoice);
        if (completedAt == null) throw new IllegalArgumentException("Không xác định được thời điểm hoàn tất đơn để kiểm tra hạn 7 ngày");
        if (now().after(Timestamp.valueOf(completedAt.toLocalDateTime().plusDays(7))))
            throw new IllegalArgumentException("Đã quá thời hạn đổi/trả 7 ngày kể từ khi hoàn tất đơn");
        return completedAt;
    }

    private Timestamp completionTimestamp(HoaDon invoice) {
        return lichSuHoaDonRepository.findByIdHoaDon_IdOrderByThoiGianDesc(invoice.getId()).stream()
                .filter(log -> {
                    String text = normalize(String.valueOf(log.getHanhDong()) + " " + String.valueOf(log.getGhiChu()));
                    return text.contains("hoan thanh") || text.contains("xac nhan da nhan hang");
                })
                .map(LichSuHoaDon::getThoiGian).filter(Objects::nonNull).findFirst().orElse(null);
    }

    private Map<String, Object> buildPreview(HoaDon source, boolean customerView) {
        HoaDon invoice = hoaDonRepository.findHoaDonDetailById(source.getId()).orElse(source);
        Timestamp completedAt = isPos(invoice) ? invoice.getNgayThanhToan() : completionTimestamp(invoice);
        String unavailable = null;
        if (invoice.getTrangThai() == null || invoice.getTrangThai() != 5 || Boolean.TRUE.equals(invoice.getDeleted())) unavailable = "Hóa đơn chưa ở trạng thái đã hoàn thành";
        else if (completedAt == null) unavailable = "Không có mốc thời gian hoàn tất để xác minh hạn đổi/trả";
        else if (now().after(Timestamp.valueOf(completedAt.toLocalDateTime().plusDays(7)))) unavailable = "Đã quá hạn 7 ngày";

        List<Map<String, Object>> items = new ArrayList<>();
        List<HoaDonChiTiet> lines = hoaDonChiTietRepository.findByHoaDonId(invoice.getId());
        BigDecimal subtotal = lines.stream().map(line -> amount(line.getGia()).multiply(BigDecimal.valueOf(line.getSoLuong() == null ? 0 : line.getSoLuong())))
                .reduce(ZERO, BigDecimal::add);
        BigDecimal discount = amount(invoice.getTienGiamHangDaApDung()).min(subtotal);
        for (HoaDonChiTiet line : lines) {
            ChiTietSanPham old = line.getIdChiTietSp();
            long reserved = Optional.ofNullable(chiTietRepository.sumReservedQuantity(line.getId(), GIU_SO_LUONG)).orElse(0L);
            int returnable = Math.max(0, (line.getSoLuong() == null ? 0 : line.getSoLuong()) - Math.toIntExact(reserved));
            BigDecimal unitPaid = actualUnitPaid(line, subtotal, discount);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("hoaDonChiTietId", line.getId()); item.put("ctspId", old.getId());
            item.put("tenSanPham", productName(old)); item.put("maSanPham", old.getIdSanPham() == null ? "" : old.getIdSanPham().getMa());
            item.put("maCtsp", old.getMa()); item.put("mauSac", old.getIdMauSac() == null ? "" : old.getIdMauSac().getTenMauSac());
            item.put("kichCo", old.getIdKichCo() == null ? "" : old.getIdKichCo().getTenKichCo());
            item.put("soLuongMua", line.getSoLuong()); item.put("soLuongConDuocTra", returnable);
            item.put("donGiaThucMua", unitPaid); item.put("loaiTru", isExcluded(old));
            item.put("cacBienTheDoi", replacementVariants(old));
            items.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("hoaDonId", invoice.getId()); result.put("maHoaDon", invoice.getMa());
        result.put("loaiDon", invoice.getLoaiDon()); result.put("nguonTao", isPos(invoice) ? "POS" : "ONLINE");
        result.put("trangThaiHoaDon", invoice.getTrangThai()); result.put("tenKhachHang", invoice.getTenKhachHang());
        result.put("soDienThoaiKhachHang", invoice.getSoDienThoaiKhachHang()); result.put("ngayHoanTat", completedAt);
        result.put("hanDoiTra", completedAt == null ? null : Timestamp.valueOf(completedAt.toLocalDateTime().plusDays(7)));
        result.put("duDieuKien", unavailable == null); result.put("lyDoKhongDuDieuKien", unavailable);
        result.put("sanPham", items); result.put("phieuDoiTra", phieuDoiTraRepository.findByHoaDon_IdOrderByNgayTaoDesc(invoice.getId()).stream()
                .map(customerView ? this::toCustomerMap : this::toMap).toList());
        return result;
    }

    private List<Map<String, Object>> replacementVariants(ChiTietSanPham old) {
        if (old.getIdSanPham() == null) return List.of();
        return old.getIdSanPham().getChiTietSanPhams().stream()
                .filter(v -> !Boolean.TRUE.equals(v.getDeleted()))
                .sorted(Comparator.comparing(ChiTietSanPham::getId))
                .map(v -> {
                    Map<String, Object> variant = new LinkedHashMap<>();
                    variant.put("id", v.getId()); variant.put("ma", v.getMa());
                    variant.put("mauSac", v.getIdMauSac() == null ? "" : v.getIdMauSac().getTenMauSac());
                    variant.put("kichCo", v.getIdKichCo() == null ? "" : v.getIdKichCo().getTenKichCo());
                    variant.put("tonKho", v.getSoLuongTonKho()); variant.put("gia", ctspService.getEffectivePrice(v));
                    return variant;
                }).toList();
    }

    private BigDecimal actualUnitPaid(HoaDonChiTiet line, BigDecimal subtotal, BigDecimal productDiscount) {
        BigDecimal unitPrice = amount(line.getGia());
        int quantity = line.getSoLuong() == null ? 0 : line.getSoLuong();
        if (quantity <= 0 || subtotal.signum() <= 0 || productDiscount.signum() <= 0) return unitPrice;
        BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
        BigDecimal allocatedLineDiscount = productDiscount.multiply(lineTotal).divide(subtotal, 2, RoundingMode.HALF_UP);
        BigDecimal perUnitDiscount = allocatedLineDiscount.divide(BigDecimal.valueOf(quantity), 2, RoundingMode.HALF_UP);
        return unitPrice.subtract(perUnitDiscount).max(ZERO);
    }

    private void requireCustomerOwns(HoaDon invoice, Integer accountId) {
        if (accountId == null) throw new SecurityException("Vui lòng đăng nhập lại");
        KhachHang customer = khachHangRepository.findByTaiKhoan_Id(accountId)
                .orElseThrow(() -> new SecurityException("Tài khoản không có hồ sơ khách hàng"));
        if (invoice.getIdKhachHang() == null || !Objects.equals(invoice.getIdKhachHang().getId(), customer.getId()))
            throw new SecurityException("Bạn không có quyền xem hoặc đổi/trả đơn hàng này");
    }

    private boolean isExcluded(ChiTietSanPham variant) {
        DanhMuc category = variant == null || variant.getIdSanPham() == null ? null : variant.getIdSanPham().getIdDanhMuc();
        String name = normalize(category == null ? "" : category.getTenDanhMuc());
        String code = normalize(category == null ? "" : category.getMaDanhMuc());
        return name.contains("boi") || name.contains("phu kien") || code.contains("boi") || code.contains("phu kien");
    }

    private static String normalizeType(String type) {
        String normalized = clean(type).toUpperCase(Locale.ROOT);
        if ("DOI_HANG".equals(normalized) || "TRA_HANG".equals(normalized)) return normalized;
        throw new IllegalArgumentException("Loại yêu cầu phải là DOI_HANG hoặc TRA_HANG");
    }

    private static String normalizeCondition(String condition) {
        if (condition == null || condition.isBlank()) return null;
        String normalized = condition.trim().toUpperCase(Locale.ROOT);
        if ("DAT_CHUAN".equals(normalized) || "HANG_LOI".equals(normalized)) return normalized;
        throw new IllegalArgumentException("Tình trạng hàng không hợp lệ");
    }

    private static String requireCondition(String condition) {
        String normalized = normalizeCondition(condition);
        if (normalized == null) throw new IllegalArgumentException("Chọn Đạt chuẩn hoặc Hàng lỗi cho từng sản phẩm");
        return normalized;
    }

    private static boolean isPos(HoaDon invoice) {
        String type = normalize(invoice.getLoaiDon());
        return type.equals("tai quay") || type.equals("tai_quay") || type.equals("pos");
    }

    private static boolean isOnline(HoaDon invoice) {
        String type = normalize(invoice.getLoaiDon());
        return type.equals("online") || type.equals("website") || type.equals("web") || type.equals("app");
    }

    private static String productName(ChiTietSanPham variant) {
        return variant != null && variant.getIdSanPham() != null ? variant.getIdSanPham().getTenSanPham() : "Sản phẩm";
    }

    private static String normalize(String value) {
        String decomposed = Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT);
        return decomposed.trim();
    }

    private static String clean(String value) { return value == null ? "" : value.trim(); }
    private static String validateNote(String value, int maxLength, String label) {
        String note = clean(value);
        if (note.length() > maxLength) throw new IllegalArgumentException(label + " không được vượt quá " + maxLength + " ký tự");
        return note;
    }
    private static boolean validPaymentMethod(String value) {
        return Set.of("TIEN_MAT", "CHUYEN_KHOAN", "THE", "VNPAY").contains(clean(value).toUpperCase(Locale.ROOT));
    }
    private static BigDecimal amount(BigDecimal value) { return value == null ? ZERO : value; }
    private static Timestamp now() { return Timestamp.valueOf(LocalDateTime.now()); }
    private static String ticketCode(Integer id) { return id == null ? "" : "DT" + String.format("%06d", id); }

    private void appendHistory(PhieuDoiTra ticket, String previousStatus, String nextStatus,
                               String action, String customerMessage, String actor, NhanVien employee) {
        lichSuRepository.save(PhieuDoiTraLichSu.builder()
                .phieuDoiTra(ticket)
                .trangThaiCu(previousStatus)
                .trangThaiMoi(nextStatus)
                .hanhDong(action)
                .noiDungKhachHang(validateNote(customerMessage, 1000, "Nội dung lịch sử"))
                .tacNhan(actor)
                .nhanVien(employee)
                .thoiGian(now())
                .build());
    }

    private Map<String, Object> toMap(PhieuDoiTra ticket) { return mapTicket(ticket, true); }
    private Map<String, Object> toCustomerMap(PhieuDoiTra ticket) { return mapTicket(ticket, false); }

    private Map<String, Object> mapTicket(PhieuDoiTra ticket, boolean includeInternalNotes) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", ticket.getId()); result.put("ma", ticketCode(ticket.getId()));
        result.put("hoaDonId", ticket.getHoaDon().getId()); result.put("maHoaDon", ticket.getHoaDon().getMa());
        result.put("nguonTao", ticket.getNguonTao()); result.put("loaiYeuCau", ticket.getLoaiYeuCau());
        result.put("trangThai", ticket.getTrangThai()); result.put("lyDo", ticket.getLyDo());
        if (includeInternalNotes) result.put("ghiChuXuLy", ticket.getGhiChuXuLy());
        result.put("huongDanBanGiao", ticket.getHuongDanBanGiao());
        result.put("tongTienHoan", ticket.getTongTienHoan());
        result.put("tongTienThuThem", ticket.getTongTienThuThem()); result.put("phuongThucHoan", ticket.getPhuongThucHoan());
        result.put("phuongThucHoanYeuCau", ticket.getPhuongThucHoanYeuCau());
        result.put("phuongThucThuThem", ticket.getPhuongThucThuThem());
        result.put("daXacNhanHoanTien", ticket.getDaXacNhanHoanTien()); result.put("daXacNhanThuThem", ticket.getDaXacNhanThuThem());
        result.put("tonKhoBienTheDaGiu", ticket.getTonKhoBienTheDaGiu());
        result.put("tenNhanVienXuLy", ticket.getNhanVienXuLy() == null ? null : ticket.getNhanVienXuLy().getTenNhanVien());
        result.put("ngayTao", ticket.getNgayTao()); result.put("ngayCapNhat", ticket.getNgayCapNhat()); result.put("ngayHoanTat", ticket.getNgayHoanTat());
        result.put("chiTiet", ticket.getChiTiet().stream().map(line -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", line.getId()); item.put("hoaDonChiTietId", line.getHoaDonChiTiet().getId());
            item.put("tenSanPham", productName(line.getCtspCu())); item.put("maCtspCu", line.getCtspCu().getMa());
            item.put("mauSacCu", line.getCtspCu().getIdMauSac() == null ? "" : line.getCtspCu().getIdMauSac().getTenMauSac());
            item.put("kichCoCu", line.getCtspCu().getIdKichCo() == null ? "" : line.getCtspCu().getIdKichCo().getTenKichCo());
            item.put("ctspMoiId", line.getCtspMoi() == null ? null : line.getCtspMoi().getId());
            item.put("mauSacMoi", line.getCtspMoi() == null || line.getCtspMoi().getIdMauSac() == null ? "" : line.getCtspMoi().getIdMauSac().getTenMauSac());
            item.put("kichCoMoi", line.getCtspMoi() == null || line.getCtspMoi().getIdKichCo() == null ? "" : line.getCtspMoi().getIdKichCo().getTenKichCo());
            item.put("soLuongTra", line.getSoLuongTra()); item.put("donGiaHoan", line.getDonGiaHoan());
            item.put("donGiaHangDoi", line.getDonGiaHangDoi()); item.put("tinhTrangHang", line.getTinhTrangHang());
            return item;
        }).toList());
        result.put("anhMinhChung", ticket.getAnhMinhChung().stream().map(AnhDoiTra::getDuongDan).toList());
        result.put("lichSu", lichSuRepository.findByPhieuDoiTra_IdOrderByThoiGianAscIdAsc(ticket.getId()).stream().map(event -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", event.getId()); item.put("trangThaiCu", event.getTrangThaiCu());
            item.put("trangThaiMoi", event.getTrangThaiMoi()); item.put("hanhDong", event.getHanhDong());
            item.put("noiDungKhachHang", event.getNoiDungKhachHang()); item.put("tacNhan", event.getTacNhan());
            item.put("tenNhanVien", event.getNhanVien() == null ? null : event.getNhanVien().getTenNhanVien());
            item.put("thoiGian", event.getThoiGian());
            return item;
        }).toList());
        return result;
    }
}
