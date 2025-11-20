package com.example;

import com.opencsv.CSVWriter;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import java.io.File;
import java.io.FileWriter;
import java.util.List;

import org.joda.time.DateTime;

// 对应UML的DataExportService，桌面端实现
public class DataExportService {
    private final Stage mainStage;
    private final DBUtil dbUtil;

    public DataExportService(Stage mainStage, DBUtil dbUtil) {
        this.mainStage = mainStage;
        this.dbUtil = dbUtil;
    }

    // 导出所有交易为CSV（桌面端选择保存路径）
    public boolean exportToCSV() {
        // 1. 选择保存路径
        FileChooser fileChooser = new FileChooser();
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "CSV文件", "*.csv"
        ));
        fileChooser.setInitialFileName("account_backup_" + System.currentTimeMillis() + ".csv");
        fileChooser.setInitialDirectory(new File(System.getProperty("user.home") + "/Desktop"));
        File saveFile = fileChooser.showSaveDialog(mainStage);
        if (saveFile == null) return false; // 用户取消选择

        // 2. 读取所有未删除的交易
        List<Transaction> transactions = dbUtil.getAllTransactions(false);

        // 3. 写入CSV
        try (CSVWriter writer = new CSVWriter(new FileWriter(saveFile))) {
            // 表头（完整交易信息，对应实验报告需求）
            writer.writeNext(new String[]{"交易ID", "时间", "金额", "分类", "支付来源", "备注", "标签"});
            
            

            // 写入交易数据
            for (Transaction t : transactions) {
                String tagStr = "";
                if (t.getTags() != null) {
                    StringBuilder sb = new StringBuilder();
                    for (Tag tag : t.getTags()) {
                        if (sb.length() > 0) {
                            sb.append(",");
                        }
                        sb.append(tag.getName());
                    }
                    tagStr = sb.toString();
                }
                writer.writeNext(new String[]{
                        t.getTransactionId(),
                        new DateTime(t.getTradeTime()).toString("yyyy-MM-dd HH:mm:ss"),
                        String.valueOf(t.getAmount()),
                        t.getCategory().getName(),
                        t.getPaymentSource(),
                        t.getRemark() == null ? "" : t.getRemark(),
                        tagStr // 标签拼接为“通勤,聚餐”
                });
            }
            return true; // 导出成功
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}