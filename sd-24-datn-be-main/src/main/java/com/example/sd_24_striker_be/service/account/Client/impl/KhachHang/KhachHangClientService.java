package com.example.sd_24_striker_be.service.account.Client.impl.KhachHang;

import com.example.sd_24_striker_be.dto.account.request.KhachHang.DiaChiKhachHangRequest;
import com.example.sd_24_striker_be.dto.account.request.KhachHang.KhachHangProfileUpdateRequest;
import com.example.sd_24_striker_be.dto.account.response.KhachHang.DiaChiKhachHangResponse;
import com.example.sd_24_striker_be.dto.account.response.KhachHang.KhachHangProfileResponse;
import com.example.sd_24_striker_be.dto.account.response.KhachHang.OrderHistoryResponse;
import com.example.sd_24_striker_be.dto.account.response.KhachHang.OrderItemResponse;
import com.example.sd_24_striker_be.dto.bill.response.HoaDonDTOResponse;
import com.example.sd_24_striker_be.dto.statistics.KhachHangOverviewResponse;
import com.example.sd_24_striker_be.common.bill.HoaDonStatus;
import com.example.sd_24_striker_be.modal.account.DiaChiKhachHang;
import com.example.sd_24_striker_be.modal.account.KhachHang;
import com.example.sd_24_striker_be.modal.account.TaiKhoan;
import com.example.sd_24_striker_be.modal.bill.HoaDon;
import com.example.sd_24_striker_be.modal.bill.HoaDonChiTiet;
import com.example.sd_24_striker_be.modal.bill.LichSuHoaDon;
import com.example.sd_24_striker_be.modal.product.ChiTietSanPham;
import com.example.sd_24_striker_be.modal.product.SanPham;
import com.example.sd_24_striker_be.repository.account.DiaChiKhachHangRepository;
import com.example.sd_24_striker_be.repository.account.KhachHang.KhachHangRepository;
import com.example.sd_24_striker_be.repository.account.TaiKhoanRepository;
import com.example.sd_24_striker_be.repository.bill.HoaDonRepository;
import com.example.sd_24_striker_be.repository.bill.HoaDonChiTietRepository;
import com.example.sd_24_striker_be.repository.bill.LichSuHoaDonRepository;
import com.example.sd_24_striker_be.service.bill.HoaDonService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.regex.Pattern;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class KhachHangClientService {

    @Autowired
    private KhachHangRepository khachHangRepository;

    @Autowired
    private TaiKhoanRepository taiKhoanRepository;

    @Autowired
    private DiaChiKhachHangRepository diaChiKhachHangRepository;

    @Autowired
    private HoaDonRepository hoaDonRepository;

    @Autowired
    private HoaDonChiTietRepository hoaDonChiTietRepository;

    @Autowired
    private LichSuHoaDonRepository lichSuHoaDonRepository;

    @Autowired
    private HoaDonService hoaDonService;

    /**
     * Khách hàng tự hủy đơn hàng của chính mình khi còn chờ cửa hàng xác nhận.
     */
    public HoaDonDTOResponse cancelOrder(TaiKhoan taiKhoan, String orderMa, String lyDo) {
        KhachHang khachHang = resolveKhachHang(taiKhoan);
        HoaDon order = findOwnedOrClaimableGuestOrder(taiKhoan, khachHang, orderMa);
        return hoaDonService.cancelOrder(order.getId(), null, khachHang.getId(), lyDo);
    }

    /**
     * Khách hàng yêu cầu hoàn hàng cho một đơn đã hoàn thành. Admin xác nhận nhận hàng
     * về kho sẽ hoàn tất luồng (xem HoaDonController#confirmReturn).
     */
    public HoaDonDTOResponse requestReturn(TaiKhoan taiKhoan, String orderMa, String lyDo) {
        KhachHang khachHang = resolveKhachHang(taiKhoan);
        HoaDon order = findOwnedOrClaimableGuestOrder(taiKhoan, khachHang, orderMa);
        return hoaDonService.requestReturn(order.getId(), khachHang.getId(), lyDo);
    }

    /** Khách xác nhận đã nhận đơn đang vận chuyển. */
    public HoaDonDTOResponse confirmDeliveryReceived(TaiKhoan taiKhoan, String orderMa) {
        KhachHang khachHang = resolveKhachHang(taiKhoan);
        HoaDon order = findOwnedOrClaimableGuestOrder(taiKhoan, khachHang, orderMa);
        return hoaDonService.confirmDeliveryReceived(order.getId(), khachHang.getId());
    }

    /**
     * Claim legacy guest invoices only after the authenticated account's email and phone both
     * match the immutable checkout contact details. This allows return/delivery actions while
     * keeping an invoice from being claimed using only a public order code.
     */
    private HoaDon findOwnedOrClaimableGuestOrder(TaiKhoan taiKhoan, KhachHang khachHang, String orderMa) {
        Optional<HoaDon> owned = hoaDonRepository.findByMaAndIdKhachHang(orderMa, khachHang);
        if (owned.isPresent()) return owned.get();

        TaiKhoan account = khachHang.getTaiKhoan() != null ? khachHang.getTaiKhoan() : taiKhoan;
        String email = account.getEmail();
        String phone = account.getSoDienThoai();
        if (email == null || email.isBlank() || phone == null || phone.isBlank()) {
            throw new RuntimeException("Không tìm thấy đơn hàng với mã: " + orderMa);
        }

        HoaDon guestOrder = hoaDonRepository.findGuestOrdersByContact(
                        KhachHangRepository.MA_KHACH_LE, email, phone)
                .stream()
                .filter(order -> orderMa.equals(order.getMa()))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng với mã: " + orderMa));

        guestOrder.setIdKhachHang(khachHang);
        return hoaDonRepository.save(guestOrder);
    }

    private KhachHang resolveKhachHang(TaiKhoan taiKhoan) {
        return khachHangRepository.findByTaiKhoan(taiKhoan)
                .or(() -> khachHangRepository.findByTaiKhoanId(taiKhoan.getId()))
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thông tin khách hàng"));
    }


    /**
     * Get customer profile by account
     */
    public KhachHangProfileResponse updateCustomerProfile(TaiKhoan taiKhoan, KhachHangProfileUpdateRequest request) {
        if (request == null) throw new IllegalArgumentException("Thiếu thông tin hồ sơ cần cập nhật");

        String name = request.getTen() == null ? "" : request.getTen().trim();
        String email = request.getEmail() == null ? "" : request.getEmail().trim();
        String phone = request.getSoDienThoai() == null ? "" : request.getSoDienThoai().trim();
        String cccd = request.getCccd() == null ? "" : request.getCccd().trim();

        if (name.isBlank()) throw new IllegalArgumentException("Họ và tên không được để trống");
        if (!Pattern.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$", email)) {
            throw new IllegalArgumentException("Email không hợp lệ");
        }
        if (!Pattern.matches("^0\\d{9}$", phone)) {
            throw new IllegalArgumentException("Số điện thoại phải gồm 10 chữ số và bắt đầu bằng số 0");
        }
        if (taiKhoanRepository.existsByEmailAndIdNot(email, taiKhoan.getId())) {
            throw new IllegalArgumentException("Email này đã được sử dụng bởi tài khoản khác");
        }
        if (taiKhoanRepository.existsBySoDienThoaiAndIdNot(phone, taiKhoan.getId())) {
            throw new IllegalArgumentException("Số điện thoại này đã được sử dụng bởi tài khoản khác");
        }
        if (!cccd.isEmpty() && !Pattern.matches("^\\d{9,12}$", cccd)) {
            throw new IllegalArgumentException("CCCD/CMND phải gồm từ 9 đến 12 chữ số");
        }
        Short gender = request.getGioiTinh();
        if (gender != null && gender != 0 && gender != 1 && gender != 2) {
            throw new IllegalArgumentException("Giới tính không hợp lệ");
        }
        LocalDate birthDate = request.getNgaySinh();
        if (birthDate != null && birthDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Ngày sinh không thể ở trong tương lai");
        }

        KhachHang customer = resolveKhachHang(taiKhoan);
        taiKhoan.setEmail(email);
        taiKhoan.setSoDienThoai(phone);
        customer.setTen(name);
        customer.setGioiTinh(gender);
        customer.setNgaySinh(birthDate == null ? null : java.sql.Date.valueOf(birthDate));
        customer.setCccd(cccd.isEmpty() ? null : cccd);
        customer.setUpdatedAt(Instant.now());

        taiKhoanRepository.save(taiKhoan);
        khachHangRepository.save(customer);
        return getCustomerProfile(taiKhoan);
    }

    public KhachHangProfileResponse getCustomerProfile(TaiKhoan taiKhoan) {
        Optional<KhachHang> khachHangOpt = khachHangRepository.findByTaiKhoan(taiKhoan);

        // If not found by TaiKhoan object, try to find by taiKhoan ID directly
        if (khachHangOpt.isEmpty()) {
            khachHangOpt = khachHangRepository.findByTaiKhoanId(taiKhoan.getId());

            if (khachHangOpt.isEmpty()) {
                throw new RuntimeException("Không tìm thấy thông tin khách hàng với taiKhoan ID: " + taiKhoan.getId());
            }
        }

        KhachHang khachHang = khachHangOpt.get();

        KhachHangProfileResponse response = new KhachHangProfileResponse();

        // Set basic customer info with null safety
        response.setId(khachHang.getId());
        response.setMa(khachHang.getMa() != null ? khachHang.getMa() : "");
        response.setTen(khachHang.getTen() != null ? khachHang.getTen() : "");
        response.setGioiTinh(khachHang.getGioiTinh());
        response.setNgaySinh(khachHang.getNgaySinh());
        response.setCccd(khachHang.getCccd() != null ? khachHang.getCccd() : "");
        response.setDeleted(khachHang.getDeleted() != null ? khachHang.getDeleted() : false);
        response.setCreatedAt(khachHang.getCreatedAt());
        response.setUpdatedAt(khachHang.getUpdatedAt());

        // Set account info with null safety
        response.setTaiKhoanId(taiKhoan.getId());
        response.setTenDangNhap(taiKhoan.getTenDangNhap() != null ? taiKhoan.getTenDangNhap() : "");
        response.setEmail(taiKhoan.getEmail() != null ? taiKhoan.getEmail() : "");
        response.setSoDienThoai(taiKhoan.getSoDienThoai() != null ? taiKhoan.getSoDienThoai() : "");

        try {
            // Get default address
            Optional<DiaChiKhachHang> defaultAddress = diaChiKhachHangRepository.findDefaultByKhachHangId(khachHang.getId());

            // Set default address info
            if (defaultAddress.isPresent()) {
                DiaChiKhachHang address = defaultAddress.get();
                response.setDefaultAddressId(address.getId());
                response.setThanhPho(address.getThanhPho() != null ? address.getThanhPho() : "");
                response.setQuan(address.getQuan() != null ? address.getQuan() : "");
                response.setPhuong(address.getPhuong() != null ? address.getPhuong() : "");
                response.setDiaChiCuThe(address.getDiaChiCuThe() != null ? address.getDiaChiCuThe() : "");
            } else {
                response.setDefaultAddressId(null);
                response.setThanhPho("");
                response.setQuan("");
                response.setPhuong("");
                response.setDiaChiCuThe("");
            }
        } catch (Exception e) {
            // Don't throw exception here, just set empty address values
            response.setDefaultAddressId(null);
            response.setThanhPho("");
            response.setQuan("");
            response.setPhuong("");
            response.setDiaChiCuThe("");
        }

        return response;
    }

    /**
     * Get all addresses for a customer
     */
    public List<DiaChiKhachHangResponse> getCustomerAddresses(TaiKhoan taiKhoan) {
        Optional<KhachHang> khachHangOpt = khachHangRepository.findByTaiKhoan(taiKhoan);
        if (khachHangOpt.isEmpty()) {
            khachHangOpt = khachHangRepository.findByTaiKhoanId(taiKhoan.getId());
        }

        if (khachHangOpt.isEmpty()) {
            throw new RuntimeException("Không tìm thấy thông tin khách hàng");
        }

        KhachHang khachHang = khachHangOpt.get();
        List<DiaChiKhachHang> addresses = diaChiKhachHangRepository.findByKhachHangId(khachHang.getId());

        return addresses.stream().map(address -> {
            DiaChiKhachHangResponse response = new DiaChiKhachHangResponse();
            response.setId(address.getId());
            response.setMa(address.getMa());
            response.setThanhPho(address.getThanhPho());
            response.setQuan(address.getQuan());
            response.setPhuong(address.getPhuong());
            response.setDiaChiCuThe(address.getDiaChiCuThe());
            response.setMacDinh(address.getMacDinh());
            response.setDeleted(address.getDeleted());

            // SỬA: Ưu tiên hiển thị Tên và SĐT của chính địa chỉ đó. Nếu bị null (data cũ) mới lấy của Tài khoản
            String tenNguoiNhan = (address.getTenNguoiNhan() != null && !address.getTenNguoiNhan().trim().isEmpty())
                    ? address.getTenNguoiNhan() : khachHang.getTen();
            String sdt = (address.getSoDienThoai() != null && !address.getSoDienThoai().trim().isEmpty())
                    ? address.getSoDienThoai() : (khachHang.getTaiKhoan() != null ? khachHang.getTaiKhoan().getSoDienThoai() : "");

            response.setTenKhachHang(tenNguoiNhan);
            response.setSoDienThoai(sdt);
            return response;
        }).collect(Collectors.toList());
    }

    /** Địa chỉ giao hàng phải đủ và đúng định dạng (trước đây backend không kiểm tra gì). */
    private void validateDiaChiRequest(DiaChiKhachHangRequest request) {
        com.example.sd_24_striker_be.common.ThongTinKhachHangValidator.throwIfInvalid(
                request.getTenNguoiNhan() != null
                        ? com.example.sd_24_striker_be.common.ThongTinKhachHangValidator.hoTen(request.getTenNguoiNhan()) : null,
                request.getSoDienThoai() != null
                        ? com.example.sd_24_striker_be.common.ThongTinKhachHangValidator.soDienThoai(request.getSoDienThoai()) : null,
                isBlank(request.getThanhPho()) ? "Tỉnh/Thành phố không được để trống" : null,
                // SỬA: Bỏ validate bắt buộc Quận/Huyện vì đã chuyển sang địa chỉ 2 cấp
                // isBlank(request.getQuan()) ? "Quận/Huyện không được để trống" : null,
                isBlank(request.getPhuong()) ? "Phường/Xã không được để trống" : null,
                com.example.sd_24_striker_be.common.ThongTinKhachHangValidator.diaChi(request.getDiaChiCuThe()));
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    /**
     * Add new address for customer
     */
    public DiaChiKhachHangResponse addCustomerAddress(TaiKhoan taiKhoan, DiaChiKhachHangRequest request) {
        Optional<KhachHang> khachHangOpt = khachHangRepository.findByTaiKhoan(taiKhoan);

        if (khachHangOpt.isEmpty()) {
            throw new RuntimeException("Không tìm thấy thông tin khách hàng");
        }

        KhachHang khachHang = khachHangOpt.get();
        validateDiaChiRequest(request);

        List<DiaChiKhachHang> existingAddresses = diaChiKhachHangRepository.findByKhachHangId(khachHang.getId());
        boolean setAsDefault = Boolean.TRUE.equals(request.getMacDinh()) || existingAddresses.isEmpty();

        // Nếu đây là địa chỉ đầu tiên thì tự đặt mặc định kể cả checkbox chưa được bật.
        if (setAsDefault) {
            existingAddresses.forEach(addr -> {
                addr.setMacDinh(false);
                diaChiKhachHangRepository.save(addr);
            });
        }

        // Generate address code
        String addressCode = generateAddressCode(khachHang.getId());

        DiaChiKhachHang newAddress = DiaChiKhachHang.builder()
                .idKhachHang(khachHang)
                .ma(addressCode)
                .thanhPho(request.getThanhPho())
                // Cột quan trong database hiện vẫn NOT NULL, dù giao diện chỉ dùng 2 cấp.
                .quan(request.getQuan() != null ? request.getQuan().trim() : "")
                .phuong(request.getPhuong())
                .diaChiCuThe(request.getDiaChiCuThe())
                // BỔ SUNG: Phải lưu Tên và SĐT vào Database thay vì chỉ set ở Response
                .tenNguoiNhan(request.getTenNguoiNhan() != null ? request.getTenNguoiNhan() : khachHang.getTen())
                .soDienThoai(request.getSoDienThoai() != null ? request.getSoDienThoai() : (khachHang.getTaiKhoan() != null ? khachHang.getTaiKhoan().getSoDienThoai() : ""))
                .macDinh(setAsDefault)
                .deleted(false)
                .build();

        DiaChiKhachHang savedAddress = diaChiKhachHangRepository.save(newAddress);

        DiaChiKhachHangResponse response = new DiaChiKhachHangResponse();
        response.setId(savedAddress.getId());
        response.setMa(savedAddress.getMa());
        response.setThanhPho(savedAddress.getThanhPho());
        response.setQuan(savedAddress.getQuan());
        response.setPhuong(savedAddress.getPhuong());
        response.setDiaChiCuThe(savedAddress.getDiaChiCuThe());
        response.setMacDinh(savedAddress.getMacDinh());
        response.setDeleted(savedAddress.getDeleted());
        response.setTenKhachHang(savedAddress.getTenNguoiNhan());
        response.setSoDienThoai(savedAddress.getSoDienThoai());

        return response;
    }

    /**
     * Update customer address
     */
    public DiaChiKhachHangResponse updateCustomerAddress(TaiKhoan taiKhoan, Integer addressId, DiaChiKhachHangRequest request) {
        Optional<KhachHang> khachHangOpt = khachHangRepository.findByTaiKhoan(taiKhoan);

        if (khachHangOpt.isEmpty()) {
            throw new RuntimeException("Không tìm thấy thông tin khách hàng");
        }

        KhachHang khachHang = khachHangOpt.get();
        validateDiaChiRequest(request);

        Optional<DiaChiKhachHang> addressOpt = diaChiKhachHangRepository.findById(addressId);
        if (addressOpt.isEmpty() || !addressOpt.get().getIdKhachHang().getId().equals(khachHang.getId())) {
            throw new RuntimeException("Không tìm thấy địa chỉ hoặc không có quyền truy cập");
        }

        DiaChiKhachHang address = addressOpt.get();

        // If setting as default, remove default from other addresses
        if (request.getMacDinh() != null && request.getMacDinh() && !address.getMacDinh()) {
            List<DiaChiKhachHang> existingAddresses = diaChiKhachHangRepository.findByKhachHangId(khachHang.getId());
            existingAddresses.forEach(addr -> {
                if (!addr.getId().equals(addressId)) {
                    addr.setMacDinh(false);
                    diaChiKhachHangRepository.save(addr);
                }
            });
        }

        // Update address
        address.setThanhPho(request.getThanhPho());
        address.setQuan(request.getQuan() != null ? request.getQuan().trim() : "");
        address.setPhuong(request.getPhuong());
        address.setDiaChiCuThe(request.getDiaChiCuThe());
        // BỔ SUNG: Cập nhật lại Tên và SĐT mới vào Database
        if(request.getTenNguoiNhan() != null) {
            address.setTenNguoiNhan(request.getTenNguoiNhan());
        }
        if(request.getSoDienThoai() != null) {
            address.setSoDienThoai(request.getSoDienThoai());
        }
        address.setMacDinh(request.getMacDinh() != null ? request.getMacDinh() : address.getMacDinh());

        DiaChiKhachHang savedAddress = diaChiKhachHangRepository.save(address);

        DiaChiKhachHangResponse response = new DiaChiKhachHangResponse();
        response.setId(savedAddress.getId());
        response.setMa(savedAddress.getMa());
        response.setThanhPho(savedAddress.getThanhPho());
        response.setQuan(savedAddress.getQuan());
        response.setPhuong(savedAddress.getPhuong());
        response.setDiaChiCuThe(savedAddress.getDiaChiCuThe());
        response.setMacDinh(savedAddress.getMacDinh());
        response.setDeleted(savedAddress.getDeleted());
        response.setTenKhachHang(savedAddress.getTenNguoiNhan());
        response.setSoDienThoai(savedAddress.getSoDienThoai());

        return response;
    }

    /**
     * Delete customer address
     */
    public void deleteCustomerAddress(TaiKhoan taiKhoan, Integer addressId) {
        Optional<KhachHang> khachHangOpt = khachHangRepository.findByTaiKhoan(taiKhoan);

        if (khachHangOpt.isEmpty()) {
            throw new RuntimeException("Không tìm thấy thông tin khách hàng");
        }

        KhachHang khachHang = khachHangOpt.get();

        Optional<DiaChiKhachHang> addressOpt = diaChiKhachHangRepository.findById(addressId);
        if (addressOpt.isEmpty() || Boolean.TRUE.equals(addressOpt.get().getDeleted())
                || !addressOpt.get().getIdKhachHang().getId().equals(khachHang.getId())) {
            throw new RuntimeException("Không tìm thấy địa chỉ hoặc không có quyền truy cập");
        }

        DiaChiKhachHang address = addressOpt.get();

        // Cannot delete default address if it's the only one
        List<DiaChiKhachHang> allAddresses = diaChiKhachHangRepository.findByKhachHangId(khachHang.getId());
        if (address.getMacDinh() && allAddresses.size() > 1) {
            // Set another address as default
            Optional<DiaChiKhachHang> nextAddress = allAddresses.stream()
                    .filter(addr -> !addr.getId().equals(addressId))
                    .findFirst();
            if (nextAddress.isPresent()) {
                nextAddress.get().setMacDinh(true);
                diaChiKhachHangRepository.save(nextAddress.get());
            }
        }

        address.setDeleted(true);
        diaChiKhachHangRepository.save(address);
    }

    /**
     * Set address as default
     */
    public void setDefaultAddress(TaiKhoan taiKhoan, Integer addressId) {
        Optional<KhachHang> khachHangOpt = khachHangRepository.findByTaiKhoan(taiKhoan);
        if (khachHangOpt.isEmpty()) {
            khachHangOpt = khachHangRepository.findByTaiKhoanId(taiKhoan.getId());
        }

        if (khachHangOpt.isEmpty()) {
            throw new RuntimeException("Không tìm thấy thông tin khách hàng");
        }

        KhachHang khachHang = khachHangOpt.get();

        Optional<DiaChiKhachHang> addressOpt = diaChiKhachHangRepository.findById(addressId);
        if (addressOpt.isEmpty() || Boolean.TRUE.equals(addressOpt.get().getDeleted())
                || !addressOpt.get().getIdKhachHang().getId().equals(khachHang.getId())) {
            throw new RuntimeException("Không tìm thấy địa chỉ hoặc không có quyền truy cập");
        }

        // Remove default from all addresses
        List<DiaChiKhachHang> allAddresses = diaChiKhachHangRepository.findByKhachHangId(khachHang.getId());
        allAddresses.forEach(addr -> {
            addr.setMacDinh(addr.getId().equals(addressId));
            diaChiKhachHangRepository.save(addr);
        });
    }

    /**
     * Get customer order history
     */
    public Page<OrderHistoryResponse> getCustomerOrderHistory(TaiKhoan taiKhoan, Pageable pageable) {
        Optional<KhachHang> khachHangOpt = khachHangRepository.findByTaiKhoan(taiKhoan);

        // If not found by TaiKhoan object, try to find by taiKhoan ID directly
        if (khachHangOpt.isEmpty()) {
            khachHangOpt = khachHangRepository.findByTaiKhoanId(taiKhoan.getId());
        }

        if (khachHangOpt.isEmpty()) {
            throw new RuntimeException("Không tìm thấy thông tin khách hàng với tài khoản ID: " + taiKhoan.getId());
        }

        KhachHang khachHang = khachHangOpt.get();

        List<HoaDon> orders = new ArrayList<>(hoaDonRepository.findByIdKhachHang(khachHang));
        TaiKhoan account = khachHang.getTaiKhoan() != null ? khachHang.getTaiKhoan() : taiKhoan;
        if (account.getEmail() != null && !account.getEmail().isBlank()
                && account.getSoDienThoai() != null && !account.getSoDienThoai().isBlank()) {
            Set<Integer> knownIds = orders.stream().map(HoaDon::getId).collect(Collectors.toSet());
            hoaDonRepository.findGuestOrdersByContact(
                            KhachHangRepository.MA_KHACH_LE, account.getEmail(), account.getSoDienThoai())
                    .stream()
                    .filter(order -> knownIds.add(order.getId()))
                    .forEach(orders::add);
        }
        orders.sort(Comparator.comparing(HoaDon::getCreatedAt,
                Comparator.nullsLast(Comparator.naturalOrder())).reversed());

        int start = (int) Math.min(pageable.getOffset(), orders.size());
        int end = Math.min(start + pageable.getPageSize(), orders.size());
        Page<HoaDon> orderPage = new PageImpl<>(orders.subList(start, end), pageable, orders.size());

        // Convert HoaDon entities to DTOs to avoid circular reference
        Page<OrderHistoryResponse> orderDTOs = orderPage.map(order -> {
            // Load order items for each order
            List<OrderItemResponse> items = hoaDonChiTietRepository.findByHoaDonId(order.getId()).stream()
                    .map(this::toOrderItemResponse)
                    .collect(Collectors.toList());

            OrderHistoryResponse orderResponse = new OrderHistoryResponse(
                    order.getId(),
                    order.getMa(),
                    order.getTenKhachHang(),
                    order.getSoDienThoaiKhachHang(),
                    order.getDiaChiKhachHang(),
                    order.getEmail(),
                    order.getTongTien(),
                    order.getTongTienSauGiam(),
                    order.getTrangThai(),
                    order.getNgayTao(),
                    order.getNgayThanhToan(),
                    order.getLoaiDon(),
                    order.getPhiVanChuyen(),
                    order.getGhiChu(),
                    order.getMaVanDon(),
                    items // Add the loaded items
            );
            orderResponse.setDonViVanChuyen(order.getDonViVanChuyen());
            orderResponse.setTenShipper(order.getTenShipper());
            orderResponse.setSdtShipper(order.getSdtShipper());
            orderResponse.setPhuongThucThanhToan(getPaymentMethodLabel(order));
            return orderResponse;
        });

        return orderDTOs;
    }

    /**
     * Get customer overview/dashboard statistics
     */
    public KhachHangOverviewResponse getCustomerOverview(TaiKhoan taiKhoan) {
        Optional<KhachHang> khachHangOpt = khachHangRepository.findByTaiKhoan(taiKhoan);

        // If not found by TaiKhoan object, try to find by taiKhoan ID directly
        if (khachHangOpt.isEmpty()) {
            khachHangOpt = khachHangRepository.findByTaiKhoanId(taiKhoan.getId());
        }

        if (khachHangOpt.isEmpty()) {
            throw new RuntimeException("Không tìm thấy thông tin khách hàng với tài khoản ID: " + taiKhoan.getId());
        }

        KhachHang khachHang = khachHangOpt.get();

        // Get order statistics
        List<HoaDon> allOrders = hoaDonRepository.findByIdKhachHang(khachHang).stream()
                // Hóa đơn chờ/giỏ hàng chưa checkout không phải đơn hàng của khách.
                .filter(order -> !Boolean.TRUE.equals(order.getDeleted()))
                .filter(order -> order.getTrangThai() != null && order.getTrangThai() != 0)
                .toList();

        long totalOrders = allOrders.size();
        long completedOrders = allOrders.stream()
                .filter(order -> order.getTrangThai() == HoaDonStatus.DA_HOAN_THANH).count();
        long processingOrders = allOrders.stream().filter(order -> {
            Short status = order.getTrangThai();
            return status == HoaDonStatus.CHO_XAC_NHAN
                    || status == HoaDonStatus.DA_XAC_NHAN
                    || status == HoaDonStatus.CHO_VAN_CHUYEN
                    || status == HoaDonStatus.DANG_VAN_CHUYEN;
        }).count();
        long cancelledOrders = allOrders.stream()
                .filter(order -> order.getTrangThai() == HoaDonStatus.DA_HUY).count();
        long returnedOrders = allOrders.stream().filter(order -> {
            Short status = order.getTrangThai();
            return status == HoaDonStatus.YEU_CAU_HOAN_HANG || status == HoaDonStatus.DA_HOAN_HANG;
        }).count();
        long exceptionOrders = allOrders.stream().filter(order -> {
            Short status = order.getTrangThai();
            return status == HoaDonStatus.GIAO_THAT_BAI || status == HoaDonStatus.HOAN_KHO;
        }).count();

        // Calculate financial statistics
        BigDecimal totalSpent = allOrders.stream()
                .filter(order -> order.getTrangThai() == 5) // Only completed orders
                .map(order -> order.getTongTienSauGiam() != null ? order.getTongTienSauGiam() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal averageOrderValue = completedOrders > 0 ?
                totalSpent.divide(BigDecimal.valueOf(completedOrders), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;

        // Get last order info
        Optional<HoaDon> lastOrder = allOrders.stream()
                .max(Comparator.comparing(HoaDon::getCreatedAt, Comparator.nullsFirst(Comparator.naturalOrder())));

        String lastOrderDate = null;
        String lastOrderStatus = null;
        BigDecimal lastOrderAmount = BigDecimal.ZERO;

        if (lastOrder.isPresent()) {
            HoaDon order = lastOrder.get();
            lastOrderDate = order.getCreatedAt().toString();
            lastOrderStatus = getStatusText(order.getTrangThai());
            lastOrderAmount = order.getTongTienSauGiam() != null ? order.getTongTienSauGiam() : BigDecimal.ZERO;
        }

        KhachHangOverviewResponse response = new KhachHangOverviewResponse();
        response.setTotalOrders(totalOrders);
        response.setCompletedOrders(completedOrders);
        response.setProcessingOrders(processingOrders);
        response.setCancelledOrders(cancelledOrders);
        response.setReturnedOrders(returnedOrders);
        response.setExceptionOrders(exceptionOrders);
        response.setTotalSpent(totalSpent);
        response.setAverageOrderValue(averageOrderValue);
        response.setCustomerName(khachHang.getTen());
        response.setCustomerCode(khachHang.getMa());
        response.setMembershipLevel("Thành viên"); // Default membership level
        response.setLoyaltyPoints(0); // Default loyalty points
        response.setLastOrderDate(lastOrderDate);
        response.setLastOrderStatus(lastOrderStatus);
        response.setLastOrderAmount(lastOrderAmount);

        return response;
    }

    /**
     * Get customer order details with items
     */
    public Map<String, Object> getCustomerOrderDetails(TaiKhoan taiKhoan, String orderId) {
        Optional<KhachHang> khachHangOpt = khachHangRepository.findByTaiKhoan(taiKhoan);

        // If not found by TaiKhoan object, try to find by taiKhoan ID directly
        if (khachHangOpt.isEmpty()) {
            khachHangOpt = khachHangRepository.findByTaiKhoanId(taiKhoan.getId());
        }

        if (khachHangOpt.isEmpty()) {
            throw new RuntimeException("Không tìm thấy thông tin khách hàng với tài khoản ID: " + taiKhoan.getId());
        }

        KhachHang khachHang = khachHangOpt.get();

        // Find order by order code and customer
        Optional<HoaDon> orderOpt = hoaDonRepository.findByMaAndIdKhachHang(orderId, khachHang);
        if (orderOpt.isEmpty() && khachHang.getTaiKhoan() != null
                && khachHang.getTaiKhoan().getEmail() != null && khachHang.getTaiKhoan().getSoDienThoai() != null
                && !khachHang.getTaiKhoan().getEmail().isBlank() && !khachHang.getTaiKhoan().getSoDienThoai().isBlank()) {
            orderOpt = hoaDonRepository.findGuestOrdersByContact(KhachHangRepository.MA_KHACH_LE,
                            khachHang.getTaiKhoan().getEmail(), khachHang.getTaiKhoan().getSoDienThoai())
                    .stream()
                    .filter(order -> orderId.equals(order.getMa()))
                    .findFirst();
        }

        if (orderOpt.isEmpty()) {
            throw new RuntimeException("Không tìm thấy đơn hàng với mã: " + orderId);
        }

        HoaDon order = orderOpt.get();

        Map<String, Object> orderInfo = new HashMap<>();
        orderInfo.put("id", order.getId());
        orderInfo.put("ma", order.getMa());
        orderInfo.put("trangThai", order.getTrangThai());
        orderInfo.put("loaiDon", order.getLoaiDon());
        orderInfo.put("ngayTao", order.getNgayTao());
        orderInfo.put("ngayThanhToan", order.getNgayThanhToan());
        orderInfo.put("tongTien", order.getTongTien());
        orderInfo.put("tongTienSauGiam", order.getTongTienSauGiam());
        orderInfo.put("phiVanChuyen", order.getPhiVanChuyen());
        orderInfo.put("donViVanChuyen", order.getDonViVanChuyen());
        orderInfo.put("maVanDon", order.getMaVanDon());
        orderInfo.put("tenShipper", order.getTenShipper());
        orderInfo.put("sdtShipper", order.getSdtShipper());
        orderInfo.put("phuongThucThanhToan", getPaymentMethodLabel(order));

        List<OrderItemResponse> items = hoaDonChiTietRepository.findByHoaDonId(order.getId()).stream()
                .map(this::toOrderItemResponse)
                .collect(Collectors.toList());

        List<Map<String, Object>> statusHistory = lichSuHoaDonRepository
                .findByIdHoaDon_IdOrderByThoiGianDesc(order.getId())
                .stream()
                .map(event -> {
                    Map<String, Object> entry = new HashMap<>();
                    entry.put("hanhDong", event.getHanhDong());
                    // The legacy column `deleted` stores the invoice status for history rows.
                    entry.put("trangThai", event.getDeleted());
                    entry.put("thoiGian", event.getThoiGian());
                    return entry;
                })
                .collect(Collectors.toList());

        Map<String, Object> orderDetails = new HashMap<>();
        orderDetails.put("order", orderInfo);
        orderDetails.put("items", items);
        orderDetails.put("statusHistory", statusHistory);

        return orderDetails;
    }

    private String getPaymentMethodLabel(HoaDon order) {
        if (order.getHinhThucThanhToan() == null || order.getHinhThucThanhToan().isEmpty()) return "";
        return order.getHinhThucThanhToan().stream()
                .filter(payment -> !Boolean.TRUE.equals(payment.getDeleted()))
                .map(payment -> payment.getIdPhuongThucThanhToan() == null
                        ? ""
                        : payment.getIdPhuongThucThanhToan().getKieuThanhToan())
                .filter(method -> method != null && !method.isBlank())
                .distinct()
                .map(method -> switch (method.trim().toUpperCase(Locale.ROOT)) {
                    case "VNPAY" -> "VNPay";
                    case "COD" -> "COD";
                    case "TIEN_MAT" -> "Tiền mặt";
                    case "CHUYEN_KHOAN" -> "Chuyển khoản";
                    default -> method.trim();
                })
                .collect(Collectors.joining(" + "));
    }

    private OrderItemResponse toOrderItemResponse(HoaDonChiTiet detail) {
        ChiTietSanPham ctsp = detail.getIdChiTietSp();
        SanPham sp = ctsp != null ? ctsp.getIdSanPham() : null;
        String tenSanPham = sp != null ? sp.getTenSanPham() : "Sản phẩm không xác định";
        String maSanPham = sp != null ? sp.getMa() : "";
        String anhSanPham = ctsp != null && ctsp.getIdAnhSanPham() != null
                ? ctsp.getIdAnhSanPham().getUrlAnh()
                : sp != null && sp.getIdAnhSanPham() != null ? sp.getIdAnhSanPham().getUrlAnh() : null;
        String mauSac = ctsp != null && ctsp.getIdMauSac() != null ? ctsp.getIdMauSac().getTenMauSac() : "";
        String kichCo = ctsp != null && ctsp.getIdKichCo() != null ? ctsp.getIdKichCo().getTenKichCo() : "";
        String thuongHieu = sp != null && sp.getIdThuongHieu() != null ? sp.getIdThuongHieu().getTenThuongHieu() : "";
        BigDecimal gia = detail.getGia() != null ? detail.getGia() : BigDecimal.ZERO;
        int soLuong = detail.getSoLuong() != null ? detail.getSoLuong() : 0;

        OrderItemResponse response = new OrderItemResponse(
                detail.getId(),
                tenSanPham,
                maSanPham,
                anhSanPham,
                mauSac,
                kichCo,
                "", // ChatLieu not available in current entity structure
                thuongHieu,
                soLuong,
                gia,
                gia.multiply(BigDecimal.valueOf(soLuong)),
                "" // Description not available in current structure
        );
        response.setIdChiTietSanPham(ctsp != null ? ctsp.getId() : null);
        return response;
    }

    private String generateAddressCode(Integer khachHangId) {
        List<DiaChiKhachHang> existingAddresses = diaChiKhachHangRepository.findByKhachHangId(khachHangId);
        int nextNumber = existingAddresses.size() + 1;
        return "DC" + String.format("%06d", khachHangId) + String.format("%03d", nextNumber);
    }

    private String getStatusText(Short status) {
        return com.example.sd_24_striker_be.common.bill.HoaDonStatus.toLabel(status);
    }
}
