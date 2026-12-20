package com.example.sd_24_striker_be.controller.Client;

import com.example.sd_24_striker_be.service.auth.CustomerSessionService;
import com.example.sd_24_striker_be.service.product.KhachHangSanPhamYeuThichService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/khach-hang-client/favorites")
@CrossOrigin(origins = "*")
public class KhachHangSanPhamYeuThichController {
    private final CustomerSessionService customerSessionService;
    private final KhachHangSanPhamYeuThichService favoritesService;

    @GetMapping
    public ResponseEntity<?> getFavorites(@RequestHeader(value = "Authorization", required = false) String authorization) {
        try {
            Integer accountId = customerSessionService.requireAccountId(authorization);
            return ResponseEntity.ok(Map.of("success", true, "data", favoritesService.getFavoriteProductIds(accountId)));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    @PostMapping("/{productId}")
    public ResponseEntity<?> addFavorite(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Integer productId) {
        try {
            Integer accountId = customerSessionService.requireAccountId(authorization);
            List<Integer> ids = favoritesService.addFavorite(accountId, productId);
            return ResponseEntity.ok(Map.of("success", true, "data", ids));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<?> removeFavorite(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Integer productId) {
        try {
            Integer accountId = customerSessionService.requireAccountId(authorization);
            List<Integer> ids = favoritesService.removeFavorite(accountId, productId);
            return ResponseEntity.ok(Map.of("success", true, "data", ids));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
}
