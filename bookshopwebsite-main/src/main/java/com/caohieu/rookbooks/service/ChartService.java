package com.caohieu.rookbooks.service;

import com.caohieu.rookbooks.dto.ChartDataDTO;
import java.util.List;

public interface ChartService {
    List<ChartDataDTO> getRevenueChartData(Integer year, Integer month, Integer week);
    List<ChartDataDTO> getSalesVolumeChartData(Integer year, Integer month, Integer week);
    List<ChartDataDTO> getTop10UsersByMonth(int month, int year);
}
