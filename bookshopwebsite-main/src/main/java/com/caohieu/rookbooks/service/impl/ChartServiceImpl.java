package com.caohieu.rookbooks.service.impl;

import com.caohieu.rookbooks.constant.OrderStatus;
import com.caohieu.rookbooks.dto.ChartDataDTO;
import com.caohieu.rookbooks.entity.Order;
import com.caohieu.rookbooks.entity.OrderDetail;
import com.caohieu.rookbooks.repository.OrderRepository;
import com.caohieu.rookbooks.service.ChartService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.springframework.data.domain.PageRequest;

@Service
@AllArgsConstructor
public class ChartServiceImpl implements ChartService {

    private final OrderRepository orderRepository;

    @Override
    public List<ChartDataDTO> getRevenueChartData(Integer year, Integer month, Integer week) {
        return getChartData(year, month, week, true);
    }

    @Override
    public List<ChartDataDTO> getSalesVolumeChartData(Integer year, Integer month, Integer week) {
        return getChartData(year, month, week, false);
    }

    @Override
    public List<ChartDataDTO> getTop10UsersByMonth(int month, int year) {
        List<Object[]> results = orderRepository.findTopUsersByMonth(month, year, PageRequest.of(0, 10));
        List<ChartDataDTO> chartDataList = new ArrayList<>();
        for (Object[] row : results) {
            String userName = (String) row[0];
            Double totalSpent = ((Number) row[1]).doubleValue();
            chartDataList.add(new ChartDataDTO(userName, totalSpent));
        }
        return chartDataList;
    }

    private List<ChartDataDTO> getChartData(Integer year, Integer month, Integer week, boolean isRevenue) {
        if (year == null) {
            year = LocalDate.now().getYear();
        }

        List<String> validStatuses = Arrays.asList(OrderStatus.DELIVERED, OrderStatus.DELIVERING);

        if (month != null && week != null) {
            // Data by day within the week
            return getDailyDataForWeek(year, month, week, validStatuses, isRevenue);
        } else if (month != null) {
            // Data by 4 weeks within the month
            return getWeeklyDataForMonth(year, month, validStatuses, isRevenue);
        } else {
            // Data by 12 months within the year
            return getMonthlyDataForYear(year, validStatuses, isRevenue);
        }
    }

    private List<ChartDataDTO> getMonthlyDataForYear(int year, List<String> statuses, boolean isRevenue) {
        List<ChartDataDTO> result = new ArrayList<>();
        for (int m = 1; m <= 12; m++) {
            LocalDate start = LocalDate.of(year, m, 1);
            LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
            double val = calculateDataForPeriod(start, end, statuses, isRevenue);
            result.add(new ChartDataDTO("Tháng " + m, val));
        }
        return result;
    }

    private List<ChartDataDTO> getWeeklyDataForMonth(int year, int month, List<String> statuses, boolean isRevenue) {
        List<ChartDataDTO> result = new ArrayList<>();
        LocalDate startMonth = LocalDate.of(year, month, 1);
        int lastDay = startMonth.lengthOfMonth();

        int[][] weekRanges = {
                {1, 7},
                {8, 14},
                {15, 21},
                {22, lastDay}
        };

        for (int i = 0; i < 4; i++) {
            int startDay = weekRanges[i][0];
            int endDay = weekRanges[i][1];
            LocalDate start = LocalDate.of(year, month, startDay);
            LocalDate end = LocalDate.of(year, month, endDay);
            double val = calculateDataForPeriod(start, end, statuses, isRevenue);
            
            String label = "Tuần " + (i + 1) + " (" + String.format("%02d/%02d", startDay, month) + " - " + String.format("%02d/%02d", endDay, month) + ")";
            result.add(new ChartDataDTO(label, val));
        }
        return result;
    }

    private List<ChartDataDTO> getDailyDataForWeek(int year, int month, int week, List<String> statuses, boolean isRevenue) {
        List<ChartDataDTO> result = new ArrayList<>();
        LocalDate startMonth = LocalDate.of(year, month, 1);
        int lastDay = startMonth.lengthOfMonth();

        int startDay = 1, endDay = 7;
        if (week == 2) { startDay = 8; endDay = 14; }
        else if (week == 3) { startDay = 15; endDay = 21; }
        else if (week == 4) { startDay = 22; endDay = lastDay; }

        for (int d = startDay; d <= endDay; d++) {
            LocalDate date = LocalDate.of(year, month, d);
            double val = calculateDataForPeriod(date, date, statuses, isRevenue);
            result.add(new ChartDataDTO(date.format(DateTimeFormatter.ofPattern("dd/MM")), val));
        }
        return result;
    }

    private double calculateDataForPeriod(LocalDate startDate, LocalDate endDate, List<String> statuses, boolean isRevenue) {
        // Convert to Date for repository
        Date start = Date.from(startDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
        Date end = Date.from(endDate.plusDays(1).atStartOfDay(ZoneId.systemDefault()).minusSeconds(1).toInstant());

        List<Order> orders = orderRepository.findByCreatedAtBetweenAndStatusIn(start, end, statuses);

        double total = 0;
        for (Order order : orders) {
            if (isRevenue) {
                total += order.getTotalPrice().doubleValue();
            } else {
                int qty = 0;
                for (OrderDetail detail : order.getOrderDetails()) {
                    qty += detail.getQuantity();
                }
                total += qty;
            }
        }
        return total;
    }
}
