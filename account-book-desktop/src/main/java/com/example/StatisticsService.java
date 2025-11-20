package com.example;

import org.knowm.xchart.PieChart;
import org.knowm.xchart.PieChartBuilder;
import org.knowm.xchart.BarChart;
import org.knowm.xchart.BarChartBuilder;
import org.knowm.xchart.swing.SwingWrapper;
import java.util.List;
import java.util.ArrayList;

// 对应UML的StatisticsService，桌面端图表实现
public class StatisticsService {
    private final DBUtil dbUtil;

    public StatisticsService(DBUtil dbUtil) {
        this.dbUtil = dbUtil;
    }

    // 1. 按时间维度统计（日/周/月/年）—— 对应实验报告功能
    public TimeStat calculateTimeStat(long startTime, long endTime) {
        // 调用数据库查询（类似安卓版，用JDBC执行SQL）
        List<Transaction> transactions = dbUtil.getTransactionsByTime(startTime, endTime);
        
        double totalIncome = 0;
        double totalExpense = 0;
        for (Transaction t : transactions) {
            if (t.getAmount() > 0) totalIncome += t.getAmount();
            else totalExpense += Math.abs(t.getAmount());
        }
        return new TimeStat(totalIncome, totalExpense, totalIncome - totalExpense);
    }

    // 2. 生成饼图（分类占比）—— 桌面端弹窗展示
    public void showPieChart(long startTime, long endTime) {
        List<Category> categories = dbUtil.getAllCategories();
        TimeStat timeStat = calculateTimeStat(startTime, endTime);
        double totalExpense = timeStat.getTotalExpense();

        // 创建饼图
        PieChart pieChart = new PieChartBuilder()
                .width(600)
                .height(400)
                .title("分类支出占比（" + TimeUtils.timeStampToStr(startTime) + "至" + TimeUtils.timeStampToStr(endTime) + "）")
                .build();

        // 添加数据（按分类计算占比）
        for (Category cat : categories) {
            double catExpense = dbUtil.getCategoryExpense(cat.getCategoryId(), startTime, endTime);
            if (catExpense > 0) {
                double ratio = (catExpense / totalExpense) * 100;
                pieChart.addSeries(cat.getName(), ratio);
            }
        }

        // 桌面端弹出图表窗口
        new SwingWrapper(pieChart).displayChart();
    }

    // 3. 生成柱状图（时间趋势）—— 桌面端弹窗展示
    public void showBarChart(List<Long> timePoints) {
        BarChart barChart = new BarChartBuilder()
                .width(800)
                .height(400)
                .title("近6个月收入趋势")
                .xAxisTitle("月份")
                .yAxisTitle("收入（元）")
                .build();

        // 添加数据（按月份统计收入）
        List<Double> incomes = new ArrayList<>();
        List<String> xLabels = new ArrayList<>();
        for (long time : timePoints) {
            double income = dbUtil.getIncomeByMonth(time);
            incomes.add(income);
            xLabels.add(TimeUtils.timeStampToMonth(time)); // 转换为“2025-10”格式
        }
        barChart.addSeries("月收入", xLabels, incomes);

        // 弹出图表窗口
        new SwingWrapper(barChart).displayChart();
    }

    // 内部类：时间统计结果
    public static class TimeStat {
        private final double totalIncome;
        private final double totalExpense;
        private final double netIncome;

        public TimeStat(double totalIncome, double totalExpense, double netIncome) {
            this.totalIncome = totalIncome;
            this.totalExpense = totalExpense;
            this.netIncome = netIncome;
        }

        // Getter省略
    }
}