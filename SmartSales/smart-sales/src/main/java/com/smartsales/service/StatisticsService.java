package com.smartsales.service;

import com.smartsales.dto.DashboardStatistics;
import com.smartsales.dto.TopProductStatistics;
import com.smartsales.entity.Order;
import com.smartsales.repository.StatisticsRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.List;

@Service
public class StatisticsService {

    private final StatisticsRepository statisticsRepository;

    public StatisticsService(
            StatisticsRepository statisticsRepository) {

        this.statisticsRepository = statisticsRepository;
    }

    public DashboardStatistics getDashboardStatistics() {

        DashboardStatistics statistics =
                new DashboardStatistics();

        statistics.setTotalOrders(
                statisticsRepository.countTotalOrders()
        );

        statistics.setCompletedOrders(
                statisticsRepository.countOrdersByStatus(
                        Order.Status.COMPLETED
                )
        );

        BigDecimal revenue =
                statisticsRepository.getTotalRevenue();

        statistics.setTotalRevenue(revenue);

        statistics.setTotalProductsSold(
                statisticsRepository.getTotalProductsSold()
        );

        statistics.setPendingOrders(
                statisticsRepository.countOrdersByStatus(
                        Order.Status.PENDING
                )
        );

        statistics.setConfirmedOrders(
                statisticsRepository.countOrdersByStatus(
                        Order.Status.CONFIRMED
                )
        );

        statistics.setProcessingOrders(
                statisticsRepository.countOrdersByStatus(
                        Order.Status.PROCESSING
                )
        );

        statistics.setCancelledOrders(
                statisticsRepository.countOrdersByStatus(
                        Order.Status.CANCELLED
                )
        );

        return statistics;
    }

    public List<TopProductStatistics> getTopSellingProducts() {

        return statisticsRepository.findTopSellingProducts(
                PageRequest.of(0, 5)
        );
    }
}