package com.example;

import com.opencsv.CSVReader;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.joda.time.DateTime;
import org.joda.time.format.DateTimeFormat;
import org.joda.time.format.DateTimeFormatter;


// 对应UML的BillRecognitionService，桌面端实现
public class BillRecognitionService {
    private final Stage mainStage; // 桌面主窗口（用于弹出文件选择器）

    public BillRecognitionService(Stage mainStage) {
        this.mainStage = mainStage;
    }

    // 1. 弹出文件选择器：选择支付宝/微信CSV账单
    public File selectBillFile() {
        FileChooser fileChooser = new FileChooser();
        // 过滤文件类型：仅CSV
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "CSV账单文件", "*.csv"
        ));
        // 设置默认打开路径（桌面）
        fileChooser.setInitialDirectory(new File(System.getProperty("user.home") + "/Desktop"));
        return fileChooser.showOpenDialog(mainStage); // 弹出选择窗口
    }

    // 2. 解析CSV文件：生成Transaction列表（对应UML的parseTransaction）
    public List<Transaction> parseBill(File csvFile, List<Category> defaultCats) {
        List<Transaction> transactions = new ArrayList<>();
        try (CSVReader reader = new CSVReader(new FileReader(csvFile))) {
            String[] nextLine;
            reader.readNext(); // 跳过表头（支付宝/微信账单第一行是字段名）

            while ((nextLine = reader.readNext()) != null) {
                // 解析支付宝账单字段（示例：0=时间，1=金额，4=支付方式）
                String timeStr = nextLine[0];
                double amount = Double.parseDouble(nextLine[1]);
                String paymentSource = nextLine[4];

                // 转换时间为时间戳（Java工具类）
                DateTimeFormatter formatter = DateTimeFormat.forPattern("yyyy-MM-dd HH:mm:ss");
                DateTime dateTime = formatter.parseDateTime(timeStr);
                long tradeTime = dateTime.getMillis();

                // 生成唯一ID（UUID）
                String transactionId = UUID.randomUUID().toString();
                // 默认分类（取第一个：餐饮美食）
                Category defaultCat = defaultCats.get(0);

                // 创建交易对象
                Transaction transaction = new Transaction(
                        transactionId, tradeTime, amount, paymentSource,
                        "", defaultCat, new ArrayList<>()
                );
                transactions.add(transaction);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return transactions;
    }
}