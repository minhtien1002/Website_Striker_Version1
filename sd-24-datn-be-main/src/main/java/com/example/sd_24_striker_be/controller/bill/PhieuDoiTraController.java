package com.example.sd_24_striker_be.controller.bill;

import com.example.sd_24_striker_be.dto.returns.CreateReturnRequest;
import com.example.sd_24_striker_be.dto.returns.InspectionRequest;
import com.example.sd_24_striker_be.dto.returns.RequestReturnEvidenceRequest;
import com.example.sd_24_striker_be.dto.returns.ReturnHandoffRequest;
import com.example.sd_24_striker_be.dto.returns.SettlementRequest;
import com.example.sd_24_striker_be.service.auth.StaffSessionService.StaffSession;
import com.example.sd_24_striker_be.service.bill.impl.PhieuDoiTraService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/doi-tra")
public class PhieuDoiTraController {
    private final PhieuDoiTraService service;

    @GetMapping("/hoa-don/preview")
    public ResponseEntity<?> preview(@RequestParam String maHoaDon) {
        return respond(() -> service.previewByCode(maHoaDon, null));
    }

    @GetMapping("/tickets")
    public ResponseEntity<?> list(@RequestParam(required = false) String status,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "50") int size) {
        return respond(() -> service.list(status, page, size));
    }

    @GetMapping("/tickets/{id}")
    public ResponseEntity<?> detail(@PathVariable Integer id) {
        return respond(() -> service.detail(id));
    }

    @PostMapping("/tickets")
    public ResponseEntity<?> createPos(@RequestBody CreateReturnRequest request,
                                       @RequestAttribute("staffSession") StaffSession staff) {
        return respond(() -> service.createPos(request, staff.employeeId()), HttpStatus.CREATED);
    }

    @PatchMapping("/tickets/{id}/inspection")
    public ResponseEntity<?> inspect(@PathVariable Integer id, @RequestBody InspectionRequest request,
                                     @RequestAttribute("staffSession") StaffSession staff) {
        return respond(() -> service.updateInspection(id, request, staff.employeeId()));
    }

    @PostMapping("/tickets/{id}/approve")
    public ResponseEntity<?> approve(@PathVariable Integer id, @RequestAttribute("staffSession") StaffSession staff) {
        return respond(() -> service.approve(id, staff.employeeId()));
    }

    @PostMapping("/tickets/{id}/reject")
    public ResponseEntity<?> reject(@PathVariable Integer id, @RequestBody Map<String, String> body,
                                    @RequestAttribute("staffSession") StaffSession staff) {
        return respond(() -> service.reject(id, body == null ? null : body.get("lyDo"), staff.employeeId()));
    }

    @PostMapping("/tickets/{id}/request-evidence")
    public ResponseEntity<?> requestEvidence(@PathVariable Integer id, @RequestBody RequestReturnEvidenceRequest request,
                                             @RequestAttribute("staffSession") StaffSession staff) {
        return respond(() -> service.requestMoreEvidence(id, request, staff.employeeId()));
    }

    @PatchMapping("/tickets/{id}/handoff")
    public ResponseEntity<?> updateHandoff(@PathVariable Integer id, @RequestBody ReturnHandoffRequest request,
                                           @RequestAttribute("staffSession") StaffSession staff) {
        return respond(() -> service.updateHandoff(id, request, staff.employeeId()));
    }

    @PostMapping("/tickets/{id}/settlement")
    public ResponseEntity<?> settlement(@PathVariable Integer id, @RequestBody SettlementRequest request,
                                        @RequestAttribute("staffSession") StaffSession staff) {
        return respond(() -> service.recordSettlement(id, request, staff.employeeId()));
    }

    @PostMapping("/tickets/{id}/complete")
    public ResponseEntity<?> complete(@PathVariable Integer id, @RequestBody(required = false) Map<String, String> body,
                                      @RequestAttribute("staffSession") StaffSession staff) {
        return respond(() -> service.complete(id, staff.employeeId(), body == null ? null : body.get("ghiChu")));
    }

    private ResponseEntity<?> respond(java.util.function.Supplier<?> operation) { return respond(operation, HttpStatus.OK); }

    private ResponseEntity<?> respond(java.util.function.Supplier<?> operation, HttpStatus successStatus) {
        try {
            return ResponseEntity.status(successStatus).body(Map.of("success", true, "data", operation.get()));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("success", false, "message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
}
