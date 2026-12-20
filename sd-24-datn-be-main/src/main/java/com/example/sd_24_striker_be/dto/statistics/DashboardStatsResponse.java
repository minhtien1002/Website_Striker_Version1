package com.example.sd_24_striker_be.dto.statistics;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStatsResponse {
    private BigDecimal totalRevenue;
    /** Sum of completed partial return/exchange refunds; separate from gross invoice revenue. */
    private BigDecimal totalRefunds;
    private Long totalOrders;
    private Long totalCustomers;
    private Long totalProducts;
    /** Orders completed inside the requested report range. */
    private Long completedOrders;
    /** Active customer records created inside the requested report range. */
    private Long newCustomers;
    
    // Today's stats for breadcrumb
    private BigDecimal todayRevenue;
    private Long todayOrders;
    private Long todayVisitors;
    
    // Revenue trend data
    private List<RevenueDataPoint> revenueData;
    /** Revenue grouped by date and source, used by the stacked sales-channel chart. */
    private List<ChannelRevenueTrendPoint> channelRevenueData;
    
    // Category performance
    private List<CategoryPerformance> categoryData;
    
    // Top products
    private List<TopProductStats> topProducts;
    
    // Recent orders
    private List<RecentOrderStats> recentOrders;
}
