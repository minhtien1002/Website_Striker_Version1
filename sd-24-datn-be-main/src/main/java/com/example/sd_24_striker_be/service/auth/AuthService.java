package com.example.sd_24_striker_be.service.auth;

import com.example.sd_24_striker_be.dto.auth.LoginRequest;
import com.example.sd_24_striker_be.dto.auth.LoginResponse;
import com.example.sd_24_striker_be.modal.account.TaiKhoan;
import com.example.sd_24_striker_be.modal.account.NhanVien;
import com.example.sd_24_striker_be.repository.account.TaiKhoanRepository;
import com.example.sd_24_striker_be.repository.account.NhanVien.NhanVienRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {

    @Autowired
    private TaiKhoanRepository taiKhoanRepository;

    @Autowired
    private NhanVienRepository nhanVienRepository;

    @Autowired
    private StaffSessionService staffSessionService;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public LoginResponse login(LoginRequest loginRequest) {
        try {
            // Tìm tài khoản theo tên đăng nhập
            Optional<TaiKhoan> taiKhoanOpt = taiKhoanRepository.findByTenDangNhap(loginRequest.getTenDangNhap());

            if (!taiKhoanOpt.isPresent()) {
                return new LoginResponse(false, "Tên đăng nhập không tồn tại");
            }

            TaiKhoan taiKhoan = taiKhoanOpt.get();

            // Kiểm tra mật khẩu: mat_khau lưu dạng bcrypt hash, phải so khớp bằng
            // BCryptPasswordEncoder.matches() chứ không được so sánh chuỗi trực tiếp
            // (so sánh .equals() với hash sẽ luôn sai vì người dùng gõ mật khẩu gốc).
            if (!passwordEncoder.matches(loginRequest.getMatKhau(), taiKhoan.getMatKhau())) {
                return new LoginResponse(false, "Mật khẩu không chính xác");
            }
            
            // Kiểm tra quyền hạn
            if (taiKhoan.getIdQuyenHan() == null) {
                return new LoginResponse(false, "Tài khoản chưa được phân quyền");
            }
            
            Integer capQuyenHan = taiKhoan.getIdQuyenHan().getCapQuyenHan();
            
            // Chỉ cho phép admin (1) và nhân viên (2) đăng nhập
            if (capQuyenHan == null || (capQuyenHan != 1 && capQuyenHan != 2)) {
                return new LoginResponse(false, "Tài khoản không có quyền truy cập hệ thống");
            }
            
            // Nếu là nhân viên (capQuyenHan = 2), kiểm tra trạng thái nhân viên
            if (capQuyenHan == 2) {
                Optional<NhanVien> nhanVienOpt = nhanVienRepository.findByIdTaiKhoan(taiKhoan);
                
                if (!nhanVienOpt.isPresent()) {
                    return new LoginResponse(false, "Không tìm thấy thông tin nhân viên");
                }
                
                NhanVien nhanVien = nhanVienOpt.get();

                // Lưu ý: riêng bảng nhan_vien/khach_hang dùng quy ước deleted = true
                // nghĩa là ĐANG HOẠT ĐỘNG (xem NhanVienServiceImpl.restoreNhanVien,
                // KhachHangRepository — ngược với các bảng khác trong hệ thống).
                if (nhanVien.getDeleted() == null || !nhanVien.getDeleted()) {
                    return new LoginResponse(false, "Tài khoản nhân viên đã bị vô hiệu hóa");
                }
            }
            
            // Đăng nhập thành công - set deleted = true (đang đăng nhập)
            taiKhoan.setDeleted(true);
            taiKhoanRepository.save(taiKhoan);
            
            // Tạo response
            LoginResponse response = new LoginResponse();
            response.setId(taiKhoan.getId());
            response.setMa(taiKhoan.getMa());
            response.setTenDangNhap(taiKhoan.getTenDangNhap());
            response.setEmail(taiKhoan.getEmail());
            response.setSoDienThoai(taiKhoan.getSoDienThoai());
            
            // Thông tin quyền hạn
            response.setTenQuyen(taiKhoan.getIdQuyenHan().getMa());
            response.setCapQuyenHan(capQuyenHan);
            final Integer[] employeeId = {null};
            nhanVienRepository.findByIdTaiKhoan(taiKhoan).ifPresent(nv -> {
                response.setNhanVienId(nv.getId());
                response.setMaNhanVien(nv.getMa());
                response.setTenNhanVien(nv.getTenNhanVien());
                employeeId[0] = nv.getId();
            });

            response.setSessionToken(staffSessionService.issue(taiKhoan.getId(), capQuyenHan, employeeId[0]));

            response.setSuccess(true);
            response.setMessage("Đăng nhập thành công");
            
            return response;
            
        } catch (Exception e) {
            return new LoginResponse(false, "Lỗi hệ thống: " + e.getMessage());
        }
    }
    
    public LoginResponse logout(Integer userId) {
        try {
            if (userId != null) {
                // Tìm tài khoản theo ID
                Optional<TaiKhoan> taiKhoanOpt = taiKhoanRepository.findById(userId);
                
                if (taiKhoanOpt.isPresent()) {
                    TaiKhoan taiKhoan = taiKhoanOpt.get();
                    // Đăng xuất - set deleted = false (không đăng nhập)
                    taiKhoan.setDeleted(false);
                    taiKhoanRepository.save(taiKhoan);
                }
            }
            
            return new LoginResponse(true, "Đăng xuất thành công");
            
        } catch (Exception e) {
            return new LoginResponse(true, "Đăng xuất thành công"); // Vẫn trả về success dù có lỗi
        }
    }
}
