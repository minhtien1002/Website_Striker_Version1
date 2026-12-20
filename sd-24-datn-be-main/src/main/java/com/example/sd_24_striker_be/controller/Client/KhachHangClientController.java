package com.example.sd_24_striker_be.controller.Client;

import com.example.sd_24_striker_be.dto.account.request.KhachHang.DiaChiKhachHangRequest;
import com.example.sd_24_striker_be.dto.account.request.KhachHang.KhachHangProfileUpdateRequest;
import com.example.sd_24_striker_be.dto.account.request.KhachHang.OrderActionRequest;
import com.example.sd_24_striker_be.dto.account.response.KhachHang.DiaChiKhachHangResponse;
import com.example.sd_24_striker_be.dto.bill.response.HoaDonDTOResponse;
import com.example.sd_24_striker_be.dto.account.response.KhachHang.KhachHangProfileResponse;
import com.example.sd_24_striker_be.dto.account.response.KhachHang.OrderHistoryResponse;
import com.example.sd_24_striker_be.dto.statistics.KhachHangOverviewResponse;
import com.example.sd_24_striker_be.dto.returns.CreateReturnRequest;
import com.example.sd_24_striker_be.dto.returns.SupplementReturnRequest;
import com.example.sd_24_striker_be.modal.account.TaiKhoan;
import com.example.sd_24_striker_be.service.account.Client.impl.KhachHang.KhachHangClientService;
import com.example.sd_24_striker_be.repository.account.TaiKhoanRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/khach-hang-client")
@CrossOrigin(origins = "*")
public class KhachHangClientController {
    @Autowired
    private com.example.sd_24_striker_be.service.auth.CustomerSessionService customerSessionService;

    @Autowired
    private KhachHangClientService khachHangClientService;
    
    @Autowired
    private TaiKhoanRepository taiKhoanRepository;

    @Autowired
    private com.example.sd_24_striker_be.service.bill.impl.PhieuDoiTraService phieuDoiTraService;

    @Autowired
    private com.example.sd_24_striker_be.service.bill.impl.ReturnProofUploadService returnProofUploadService;


    /**
     * Get current logged-in customer profile
     */
    @GetMapping("/profile")
    public ResponseEntity<?> getCustomerProfile(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(required = false) Integer taiKhoanId) {
        try {
            Integer authenticatedAccountId = customerSessionService.requireAccountId(authorization);
            if (taiKhoanId != null && !taiKhoanId.equals(authenticatedAccountId)) {
                throw new SecurityException("Không có quyền xem hồ sơ của tài khoản khác");
            }
            Optional<TaiKhoan> taiKhoanOpt = taiKhoanRepository.findById(authenticatedAccountId);
            
            if (taiKhoanOpt.isEmpty()) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "Không tìm thấy tài khoản");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
            }
            
            TaiKhoan taiKhoan = taiKhoanOpt.get();
            KhachHangProfileResponse profile = khachHangClientService.getCustomerProfile(taiKhoan);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Lấy thông tin khách hàng thành công");
            response.put("data", profile);
            
            return ResponseEntity.ok(response);
        } catch (SecurityException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "Lỗi khi lấy thông tin khách hàng: " + e.getMessage());
            
            return ResponseEntity.status(statusFor(e)).body(errorResponse);
        }
    }

    /**
     * Get customer overview/dashboard statistics
     */
    @GetMapping("/overview")
    public ResponseEntity<?> getCustomerOverview(@RequestParam Integer taiKhoanId) {
        try {
            Optional<TaiKhoan> taiKhoanOpt = taiKhoanRepository.findById(taiKhoanId);
            if (taiKhoanOpt.isEmpty()) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "Không tìm thấy tài khoản");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
            }
            
            KhachHangOverviewResponse overview = khachHangClientService.getCustomerOverview(taiKhoanOpt.get());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Lấy tổng quan khách hàng thành công");
            response.put("data", overview);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "Lỗi khi lấy tổng quan khách hàng: " + e.getMessage());
            
            return ResponseEntity.status(statusFor(e)).body(errorResponse);
        }
    }

    /**
     * Get customer order history with pagination
     */
    @GetMapping("/orders")
    public ResponseEntity<?> getCustomerOrderHistory(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            Integer taiKhoanId = customerSessionService.requireAccountId(authorization);
            Optional<TaiKhoan> taiKhoanOpt = taiKhoanRepository.findById(taiKhoanId);
            if (taiKhoanOpt.isEmpty()) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "Không tìm thấy tài khoản");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
            }
            
            Pageable pageable = PageRequest.of(page, size);
            Page<OrderHistoryResponse> orders = khachHangClientService.getCustomerOrderHistory(taiKhoanOpt.get(), pageable);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Lấy lịch sử đơn hàng thành công");
            response.put("data", orders);
            
            return ResponseEntity.ok(response);
        } catch (SecurityException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "Lỗi khi lấy lịch sử đơn hàng: " + e.getMessage());
            
            return ResponseEntity.status(statusFor(e)).body(errorResponse);
        }
    }

    /**
     * Customer cancels their own order while it awaits store confirmation.
     */
    @PostMapping("/orders/{orderMa}/huy")
    public ResponseEntity<?> cancelOrder(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable String orderMa,
            @RequestBody OrderActionRequest request) {
        try {
            Integer taiKhoanId = customerSessionService.requireAccountId(authorization);
            Optional<TaiKhoan> taiKhoanOpt = taiKhoanRepository.findById(taiKhoanId);
            if (taiKhoanOpt.isEmpty()) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "Không tìm thấy tài khoản");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
            }

            HoaDonDTOResponse result = khachHangClientService.cancelOrder(taiKhoanOpt.get(), orderMa, request.getLyDo());

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Hủy đơn hàng thành công");
            response.put("data", result);
            return ResponseEntity.ok(response);
        } catch (SecurityException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        }
    }

    /**
     * Customer requests a return for a completed order. Admin must confirm receipt of the
     * returned goods (admin endpoint) before stock is restored and the return is finalized.
     */
    @PostMapping("/orders/{orderMa}/yeu-cau-hoan-hang")
    public ResponseEntity<?> requestReturn(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable String orderMa,
            @RequestBody OrderActionRequest request) {
        try {
            Integer taiKhoanId = customerSessionService.requireAccountId(authorization);
            Optional<TaiKhoan> taiKhoanOpt = taiKhoanRepository.findById(taiKhoanId);
            if (taiKhoanOpt.isEmpty()) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "Không tìm thấy tài khoản");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
            }

            HoaDonDTOResponse result = khachHangClientService.requestReturn(taiKhoanOpt.get(), orderMa, request.getLyDo());

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Đã ghi nhận yêu cầu hoàn hàng");
            response.put("data", result);
            return ResponseEntity.ok(response);
        } catch (SecurityException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        }
    }

    @PutMapping("/profile")
    public ResponseEntity<?> updateCustomerProfile(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody KhachHangProfileUpdateRequest request) {
        try {
            Integer accountId = customerSessionService.requireAccountId(authorization);
            Optional<TaiKhoan> account = taiKhoanRepository.findById(accountId);
            if (account.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                        "success", false,
                        "message", "Không tìm thấy tài khoản"
                ));
            }

            KhachHangProfileResponse profile = khachHangClientService.updateCustomerProfile(account.get(), request);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Đã lưu thông tin tài khoản",
                    "data", profile
            ));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                    "success", false,
                    "message", e.getMessage()
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage()
            ));
        } catch (Exception e) {
            return ResponseEntity.status(statusFor(e)).body(Map.of(
                    "success", false,
                    "message", "Không thể cập nhật hồ sơ: " + e.getMessage()
            ));
        }
    }

    /** Chỉ khách hàng sở hữu đơn mới được xác nhận đã nhận kiện hàng. */
    @PostMapping("/orders/{orderMa}/xac-nhan-da-nhan")
    public ResponseEntity<?> confirmDeliveryReceived(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable String orderMa) {
        try {
            Integer taiKhoanId = customerSessionService.requireAccountId(authorization);
            Optional<TaiKhoan> taiKhoanOpt = taiKhoanRepository.findById(taiKhoanId);
            if (taiKhoanOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("success", false, "message", "Không tìm thấy tài khoản"));
            }

            HoaDonDTOResponse result = khachHangClientService.confirmDeliveryReceived(taiKhoanOpt.get(), orderMa);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Đã xác nhận nhận hàng",
                    "data", result));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    /**
     * Get customer order details by order ID
     */
    @GetMapping("/orders/{orderId}")
    public ResponseEntity<?> getCustomerOrderDetails(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable String orderId) {
        try {
            Integer taiKhoanId = customerSessionService.requireAccountId(authorization);
            Optional<TaiKhoan> taiKhoanOpt = taiKhoanRepository.findById(taiKhoanId);
            if (taiKhoanOpt.isEmpty()) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "Không tìm thấy tài khoản");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
            }
            
            // Get order details with items
            Map<String, Object> orderDetails = khachHangClientService.getCustomerOrderDetails(taiKhoanOpt.get(), orderId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Lấy chi tiết đơn hàng thành công");
            response.put("data", orderDetails);

            return ResponseEntity.ok(response);
        } catch (SecurityException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "Lỗi khi lấy chi tiết đơn hàng: " + e.getMessage());

            // Đơn không tồn tại / không thuộc khách này là lỗi phía client (404), không phải 500
            HttpStatus status = e.getMessage() != null && e.getMessage().startsWith("Không tìm thấy")
                    ? HttpStatus.NOT_FOUND : HttpStatus.INTERNAL_SERVER_ERROR;
            return ResponseEntity.status(status).body(errorResponse);
        }
    }

    @GetMapping("/orders/{orderCode}/return-options")
    public ResponseEntity<?> getReturnOptions(@RequestHeader(value = "Authorization", required = false) String authorization,
                                              @PathVariable String orderCode) {
        try {
            Integer accountId = customerSessionService.requireAccountId(authorization);
            return ResponseEntity.ok(Map.of("success", true, "data", phieuDoiTraService.previewByCode(orderCode, accountId)));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    @GetMapping("/orders/{orderCode}/return-requests")
    public ResponseEntity<?> getReturnRequests(@RequestHeader(value = "Authorization", required = false) String authorization,
                                                @PathVariable String orderCode) {
        try {
            Integer accountId = customerSessionService.requireAccountId(authorization);
            return ResponseEntity.ok(Map.of("success", true, "data", phieuDoiTraService.getCustomerTickets(orderCode, accountId)));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    @GetMapping("/return-requests")
    public ResponseEntity<?> getCustomerReturnRequests(@RequestHeader(value = "Authorization", required = false) String authorization) {
        try {
            Integer accountId = customerSessionService.requireAccountId(authorization);
            return ResponseEntity.ok(Map.of("success", true, "data", phieuDoiTraService.getCustomerTickets(accountId)));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    @PostMapping("/orders/{orderCode}/return-requests")
    public ResponseEntity<?> createReturnRequest(@RequestHeader(value = "Authorization", required = false) String authorization,
                                                  @PathVariable String orderCode,
                                                  @RequestBody CreateReturnRequest request) {
        try {
            Integer accountId = customerSessionService.requireAccountId(authorization);
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("success", true,
                    "data", phieuDoiTraService.createOnline(orderCode, request, accountId)));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    @PostMapping("/return-requests/{ticketId}/cancel")
    public ResponseEntity<?> cancelReturnRequest(@RequestHeader(value = "Authorization", required = false) String authorization,
                                                  @PathVariable Integer ticketId) {
        try {
            Integer accountId = customerSessionService.requireAccountId(authorization);
            return ResponseEntity.ok(Map.of("success", true, "data", phieuDoiTraService.cancelByCustomer(ticketId, accountId)));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    @PostMapping("/orders/{orderCode}/return-requests/{ticketId}/supplement")
    public ResponseEntity<?> supplementReturnRequest(@RequestHeader(value = "Authorization", required = false) String authorization,
                                                      @PathVariable String orderCode,
                                                      @PathVariable Integer ticketId,
                                                      @RequestBody SupplementReturnRequest request) {
        try {
            Integer accountId = customerSessionService.requireAccountId(authorization);
            return ResponseEntity.ok(Map.of("success", true, "data",
                    phieuDoiTraService.supplementByCustomer(orderCode, ticketId, accountId, request)));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    @PostMapping(value = "/return-proof", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadReturnProof(@RequestHeader(value = "Authorization", required = false) String authorization,
                                               @RequestPart("files") List<MultipartFile> files) {
        try {
            customerSessionService.requireAccountId(authorization);
            return ResponseEntity.ok(Map.of("success", true, "data", returnProofUploadService.upload(files)));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    /**
     * Get all addresses for current customer
     */
    @GetMapping("/addresses")
    public ResponseEntity<?> getCustomerAddresses(@RequestParam Integer taiKhoanId) {
        try {
            Optional<TaiKhoan> taiKhoanOpt = taiKhoanRepository.findById(taiKhoanId);
            if (taiKhoanOpt.isEmpty()) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "Không tìm thấy tài khoản");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
            }
            
            List<DiaChiKhachHangResponse> addresses = khachHangClientService.getCustomerAddresses(taiKhoanOpt.get());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Lấy danh sách địa chỉ thành công");
            response.put("data", addresses);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "Lỗi khi lấy danh sách địa chỉ: " + e.getMessage());
            
            return ResponseEntity.status(statusFor(e)).body(errorResponse);
        }
    }

    /**
     * Add new address for current customer
     */
    @PostMapping("/addresses")
    public ResponseEntity<?> addCustomerAddress(
            @RequestParam Integer taiKhoanId,
            @RequestBody DiaChiKhachHangRequest request) {
        try {
            Optional<TaiKhoan> taiKhoanOpt = taiKhoanRepository.findById(taiKhoanId);
            if (taiKhoanOpt.isEmpty()) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "Không tìm thấy tài khoản");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
            }
            
            DiaChiKhachHangResponse newAddress = khachHangClientService.addCustomerAddress(taiKhoanOpt.get(), request);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Thêm địa chỉ thành công");
            response.put("data", newAddress);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "Lỗi khi thêm địa chỉ: " + e.getMessage());
            
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        }
    }

    /**
     * Update customer address
     */
    @PutMapping("/addresses/{addressId}")
    public ResponseEntity<?> updateCustomerAddress(
            @RequestParam Integer taiKhoanId,
            @PathVariable Integer addressId,
            @RequestBody DiaChiKhachHangRequest request) {
        try {
            Optional<TaiKhoan> taiKhoanOpt = taiKhoanRepository.findById(taiKhoanId);
            if (taiKhoanOpt.isEmpty()) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "Không tìm thấy tài khoản");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
            }
            
            DiaChiKhachHangResponse updatedAddress = khachHangClientService.updateCustomerAddress(taiKhoanOpt.get(), addressId, request);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Cập nhật địa chỉ thành công");
            response.put("data", updatedAddress);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "Lỗi khi cập nhật địa chỉ: " + e.getMessage());
            
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        }
    }

    /**
     * Delete customer address
     */
    @DeleteMapping("/addresses/{addressId}")
    public ResponseEntity<?> deleteCustomerAddress(
            @RequestParam Integer taiKhoanId,
            @PathVariable Integer addressId) {
        try {
            Optional<TaiKhoan> taiKhoanOpt = taiKhoanRepository.findById(taiKhoanId);
            if (taiKhoanOpt.isEmpty()) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "Không tìm thấy tài khoản");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
            }
            
            khachHangClientService.deleteCustomerAddress(taiKhoanOpt.get(), addressId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Xóa địa chỉ thành công");
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "Lỗi khi xóa địa chỉ: " + e.getMessage());
            
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        }
    }

    /**
     * Set address as default
     */
    @PutMapping("/addresses/{addressId}/set-default")
    public ResponseEntity<?> setDefaultAddress(
            @RequestParam Integer taiKhoanId,
            @PathVariable Integer addressId) {
        try {
            Optional<TaiKhoan> taiKhoanOpt = taiKhoanRepository.findById(taiKhoanId);
            if (taiKhoanOpt.isEmpty()) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "Không tìm thấy tài khoản");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
            }
            
            khachHangClientService.setDefaultAddress(taiKhoanOpt.get(), addressId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Đặt địa chỉ mặc định thành công");
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "Lỗi khi đặt địa chỉ mặc định: " + e.getMessage());
            
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        }
    }

    /** "Không tìm thấy ..." (tài khoản không phải khách hàng, sai id...) là 404 chứ không phải 500. */
    private HttpStatus statusFor(Exception e) {
        return e.getMessage() != null && e.getMessage().startsWith("Không tìm thấy")
                ? HttpStatus.NOT_FOUND : HttpStatus.INTERNAL_SERVER_ERROR;
    }
}
