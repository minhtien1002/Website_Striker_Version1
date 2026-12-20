package com.example.sd_24_striker_be.config;

import com.example.sd_24_striker_be.service.auth.StaffSessionService;
import com.example.sd_24_striker_be.service.auth.StaffSessionService.StaffSession;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class StaffAuthorizationInterceptor implements HandlerInterceptor {
    private final StaffSessionService sessions;
    private static final Set<String> PRODUCT_READ_PREFIXES = Set.of(
            "/api/san-pham", "/api/chi-tiet-san-pham", "/api/thuong-hieu", "/api/mau-sac",
            "/api/kich-co", "/api/chat-lieu", "/api/danh-muc");

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String method = request.getMethod();
        String path = request.getRequestURI();
        if ("OPTIONS".equalsIgnoreCase(method) || !path.startsWith("/api/")) return true;

        // Customer web authentication and payment APIs maintain their own customer session checks.
        if (path.startsWith("/api/auth-client") || path.startsWith("/api/khach-hang-client")
                || path.startsWith("/api/ban-hang-client") || path.startsWith("/api/client-payment")
                || path.startsWith("/api/vouchers") || path.startsWith("/api/payment")) return true;
        // Public campaign page only exposes currently active public vouchers, never customer-specific vouchers.
        if ("GET".equals(method) && "/api/phieu-giam-gia/active/public".equals(path)) return true;
        // Checkout may request an eligibility quote for public vouchers without a staff session.
        // Requests containing a customer ID remain protected by staff authorization so a client
        // cannot enumerate another customer's private vouchers.
        if ("GET".equals(method) && "/api/phieu-giam-gia/kha-dung".equals(path)
                && (request.getParameter("khachHangId") == null || request.getParameter("khachHangId").isBlank())) return true;
        if ("/api/auth/login".equals(path)) return true;

        StaffSession session = sessions.find(request.getHeader("Authorization"));
        if (session == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Phiên làm việc không hợp lệ hoặc đã hết hạn");
            return false;
        }
        request.setAttribute("staffSession", session);

        if (session.roleLevel() == 1) return true;
        if (session.roleLevel() != 2) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Tài khoản không có quyền truy cập khu vực quản trị");
            return false;
        }

        boolean allowed = isEmployeeOperation(method, path);
        if (!allowed) response.sendError(HttpServletResponse.SC_FORBIDDEN, "Nhân viên không có quyền thực hiện thao tác này");
        return allowed;
    }

    private boolean isEmployeeOperation(String method, String path) {
        if (path.startsWith("/api/ban-hang/")) {
            return !("PUT".equals(method) && path.matches("/api/ban-hang/huy-don/\\d+"));
        }

        if (path.startsWith("/api/gio-hang/")) {
            boolean cartPath = path.matches("/api/gio-hang/hoa-don/\\d+(?:/(?:them-san-pham|cap-nhat/\\d+|xoa/\\d+|xoa-tat-ca))?");
            return cartPath && Set.of("GET", "POST", "PUT", "DELETE").contains(method);
        }

        if (path.startsWith("/api/hoa-don/")) return "GET".equals(method);

        // Return/exchange work is a cashier operation. The backend service still validates
        // invoice ownership, ticket status, settlement confirmation, and stock in transaction.
        if (path.startsWith("/api/doi-tra/")) {
            return Set.of("GET", "POST", "PATCH").contains(method)
                    && (path.startsWith("/api/doi-tra/hoa-don/") || path.startsWith("/api/doi-tra/tickets"));
        }

        if (path.equals("/api/khach-hang") || path.startsWith("/api/khach-hang/")) {
            if ("GET".equals(method)) return path.equals("/api/khach-hang/home");
            return false;
        }

        if (path.equals("/api/phieu-giam-gia") || path.startsWith("/api/phieu-giam-gia/")) {
            if ("GET".equals(method)) return path.matches("/api/phieu-giam-gia/(active(/(public|customer/\\d+))?|kha-dung|can-apply/[^/]+(/customer/[^/]+)?)");
            return ("POST".equals(method) || "DELETE".equals(method))
                    && (path.matches("/api/phieu-giam-gia/apply/[^/]+/invoice/[^/]+")
                    || path.matches("/api/phieu-giam-gia/remove/invoice/[^/]+"));
        }

        if ("GET".equals(method)) {
            return PRODUCT_READ_PREFIXES.stream().anyMatch(prefix -> path.equals(prefix) || path.startsWith(prefix + "/"));
        }
        return false;
    }
}
