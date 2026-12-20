package com.example.sd_24_striker_be.dto.statistics;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** Giá trị đơn theo ngày và nguồn bán; không phải số tiền thực thu. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChannelRevenueTrendPoint {
    private String date;
    private String maKenh;
    private BigDecimal doanhThu;
    private Long soHoaDon;
}
