package com.example.sd_24_striker_be.dto.statistics;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Giá trị đơn của một nguồn bán hàng, không phải tiền đã thực thu.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentChannelRevenue {

    /** Mã nguồn đơn: ONLINE | TAI_QUAY | KHAC. */
    private String maKenh;

    /** Nhãn tiếng Việt để hiển thị. */
    private String tenKenh;

    /** Tổng tiền sau giảm của các hóa đơn thuộc kênh này. */
    private BigDecimal doanhThu;

    /** Số hóa đơn thuộc kênh này. */
    private Long soHoaDon;

    /** Tỉ trọng doanh thu trên tổng, đơn vị phần trăm, làm tròn 2 chữ số. */
    private BigDecimal tiTrong;
}
