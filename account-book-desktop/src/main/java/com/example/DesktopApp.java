package com.example;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.apache.commons.lang3.ObjectUtils.Null;
import org.joda.time.DateTime;
import org.joda.time.format.DateTimeFormat;
import org.joda.time.format.DateTimeFormatter;


import javafx.application.Application;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

// 桌面应用主入口：对应UML的UITab（导航切换）
public class DesktopApp extends Application {
    private BorderPane mainLayout; // 主布局（顶部菜单+左侧导航+主内容）
    private DBUtil dbUtil; // 数据库工具
    private BillRecognitionService recognitionService; // 账单识别服务
    private StatisticsService statisticsService; // 统计服务
    private DataExportService exportService; // 导出服务

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("记账本系统（桌面版）");
        primaryStage.setWidth(1000);
        primaryStage.setHeight(700);

        // 初始化核心服务
        dbUtil = new DBUtil();
        recognitionService = new BillRecognitionService(primaryStage);
        statisticsService = new StatisticsService(dbUtil);
        exportService = new DataExportService(primaryStage, dbUtil);

        // 1. 顶部菜单栏（文件、编辑、统计、帮助）
        MenuBar menuBar = createMenuBar();

        // 2. 左侧导航栏（首页、统计、查找、设置）
        ListView<String> navList = createNavList();

        // 3. 主内容区（默认显示首页：最近10条交易）
        mainLayout = new BorderPane();
        mainLayout.setTop(menuBar);
        mainLayout.setLeft(navList);
        showHomePage(); // 默认加载首页

        // 4. 显示主窗口
        Scene scene = new Scene(mainLayout);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    // 1. 创建顶部菜单栏
    private MenuBar createMenuBar() {
        MenuBar menuBar = new MenuBar();

        // （1）文件菜单：新建交易、导出数据、退出
        Menu fileMenu = new Menu("文件");
        MenuItem newTradeItem = new MenuItem("手动添加交易");
        newTradeItem.setOnAction(e -> showAddTradeDialog()); // 弹出添加弹窗
        MenuItem exportItem = new MenuItem("导出数据");
        exportItem.setOnAction(e -> {
            boolean success = exportService.exportToCSV();
            showAlert(success ? "导出成功！" : "导出失败！");
        });
        MenuItem exitItem = new MenuItem("退出");
        exitItem.setOnAction(e -> System.exit(0));
        fileMenu.getItems().addAll(newTradeItem, exportItem, exitItem);

        // （2）统计菜单：显示饼图、柱状图
        Menu statMenu = new Menu("统计");
        MenuItem pieItem = new MenuItem("分类占比饼图");
        DateTime dateTime = null;
        pieItem.setOnAction(e -> {
            // 统计本月数据（示例）
            long start = dateTime
            .withDayOfMonth(1)
            .withTimeAtStartOfDay()
            .getMillis();
            long end = dateTime
            .dayOfMonth()
            .withMaximumValue()
            .withTime(23, 59, 59, 999)
            .getMillis();
            statisticsService.showPieChart(start, end);
        });
        MenuItem barItem = new MenuItem("收入趋势柱状图");
        barItem.setOnAction(e -> {
            
        });
        statMenu.getItems().addAll(pieItem, barItem);

        menuBar.getMenus().addAll(fileMenu, statMenu);
        return menuBar;
    }

    // 2. 创建左侧导航栏
    private ListView<String> createNavList() {
        ListView<String> navList = new ListView<>();
        navList.getItems().addAll("首页", "统计分析", "查找筛选", "分类/标签管理");
        navList.setPrefWidth(200);

        // 导航切换逻辑
        navList.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            switch (newVal) {
                case "首页":
                    showHomePage();
                    break;
                case "统计分析":
                    showStatPage();
                    break;
                case "查找筛选":
                    showSearchPage();
                    break;
                case "分类/标签管理":
                    showCategoryTagPage();
                    break;
            }
        });
        return navList;
    }

    private void showModifyTradeDialog(Transaction selected) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("修改交易");

        // 初始化控件并设置选中交易的当前值
        TextField amountField = new TextField(String.valueOf(Math.abs(selected.getAmount())));
        ToggleGroup typeGroup = new ToggleGroup();
        RadioButton incomeBtn = new RadioButton("收入");
        RadioButton expenseBtn = new RadioButton("支出");
        incomeBtn.setToggleGroup(typeGroup);
        expenseBtn.setToggleGroup(typeGroup);
        // 根据金额正负设置默认选中（收入为正，支出为负）
        if (selected.getAmount() > 0) {
            incomeBtn.setSelected(true);
        } else {
            expenseBtn.setSelected(true);
        }

        ComboBox<Category> categoryBox = new ComboBox<>();
        categoryBox.getItems().addAll(dbUtil.getAllCategories());
        categoryBox.setValue(selected.getCategory()); // 选中当前分类

        // 其他控件（时间、支付来源等）类似...

        ButtonType confirmBtn = new ButtonType("确认修改", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(confirmBtn, ButtonType.CANCEL);

        // 布局组装（省略，参考showAddTradeDialog）
        // dialog.getDialogPane().setContent(...);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == confirmBtn) {
                // 读取修改后的值并更新交易对象
                double newAmount = Double.parseDouble(amountField.getText());
                if (expenseBtn.isSelected()) {
                    newAmount = -Math.abs(newAmount);
                }
                selected.setAmount(newAmount);
                selected.setCategory(categoryBox.getValue());
                // 更新其他属性...

                // 保存到数据库（需实现dbUtil的更新方法）
                dbUtil.deleteTransaction(selected.getTransactionId());
                dbUtil.insertTransaction(selected);
                // 刷新首页
                showHomePage();
            }
            return null;
        });

        dialog.showAndWait();
    }

    // 3. 首页：显示最近10条交易（TableView）
    private void showHomePage() {
        // （1）创建表格：列对应交易核心信息（时间、分类、金额、来源）
        TableView<Transaction> tradeTable = new TableView<>();
        
        // 时间列
        TableColumn<Transaction, String> timeCol = new TableColumn<>("交易时间");
        timeCol.setCellValueFactory(cellData -> new SimpleStringProperty(
                new DateTime(cellData.getValue().getTradeTime()).toString("yyyy-MM-dd HH:mm:ss")
        ));
        
        // 分类列
        TableColumn<Transaction, String> categoryCol = new TableColumn<>("分类");
        categoryCol.setCellValueFactory(cellData -> new SimpleStringProperty(
                cellData.getValue().getCategory().getName()
        ));
        
        // 金额列（收支颜色区分：绿收入/红支出）
        TableColumn<Transaction, String> amountCol = new TableColumn<>("金额");
        amountCol.setCellValueFactory(cellData -> new SimpleStringProperty(
                cellData.getValue().getAmount() > 0 ? 
                "+" + cellData.getValue().getAmount() : 
                String.valueOf(cellData.getValue().getAmount())
        ));
        // 设置颜色
        amountCol.setCellFactory(col -> new TableCell<Transaction, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (item != null) {
                    setText(item);
                    // 收入绿，支出红
                    setTextFill(item.startsWith("+") ? javafx.scene.paint.Color.GREEN : javafx.scene.paint.Color.RED);
                }
            }
        });
        
        // 支付来源列
        TableColumn<Transaction, String> sourceCol = new TableColumn<>("支付来源");
        sourceCol.setCellValueFactory(cellData -> new SimpleStringProperty(
                cellData.getValue().getPaymentSource()
        ));
        
        // 添加列到表格
        // 1. 创建一个明确泛型的列表，指定列的类型为 TableColumn<Transaction, ?>
        List<TableColumn<Transaction, ?>> columns = new ArrayList<>();
        // 2. 将所有列添加到列表
        columns.add(timeCol);
        columns.add(categoryCol);
        columns.add(amountCol);
        columns.add(sourceCol);
        // 3. 通过列表添加到表格
        tradeTable.getColumns().addAll(columns);

        // （2）加载最近10条交易（对应实验报告需求）
        List<Transaction> recentTrades = dbUtil.getAllTransactions(false);
if(recentTrades.size()!=0)
{
    System.out.print(new DateTime(recentTrades.get(0).getTradeTime()).toString("yyyy-MM-dd HH:mm:ss"));
    System.out.print(recentTrades.get(0).getCategory().getName());
    System.out.print(recentTrades.get(0).getAmount() > 0 ? 
                "+" + recentTrades.get(0).getAmount() : 
                String.valueOf(recentTrades.get(0).getAmount()));

}
        tradeTable.getItems().addAll(recentTrades);



        
        // （3）右键菜单：修改/删除交易
        ContextMenu contextMenu = new ContextMenu();
        MenuItem modifyItem = new MenuItem("修改交易");
        modifyItem.setOnAction(e -> {
            Transaction selected = tradeTable.getSelectionModel().getSelectedItem();
            if (selected != null) showModifyTradeDialog(selected);
        });
        MenuItem deleteItem = new MenuItem("删除交易");
        deleteItem.setOnAction(e -> {
            Transaction selected = tradeTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                dbUtil.deleteTransaction(selected.getTransactionId());
                showHomePage(); // 刷新首页
            }
        });
        contextMenu.getItems().addAll(modifyItem, deleteItem);
        tradeTable.setContextMenu(contextMenu);
        
        // （4）添加到主布局
        mainLayout.setCenter(tradeTable);
    }


    // 4. 手动添加交易弹窗（3步流程，对应实验报告需求）
    private void showAddTradeDialog() {
        // 弹窗布局：表单式（3步：填写金额→选择分类/来源→确认）
        Dialog<Transaction> dialog = new Dialog<>();
        dialog.setTitle("手动添加交易");
        
        // （1）步骤1：填写金额（收入/支出选择）
        TextField amountField = new TextField();
        ToggleGroup typeGroup = new ToggleGroup();
        RadioButton incomeBtn = new RadioButton("收入");
        RadioButton expenseBtn = new RadioButton("支出");
        incomeBtn.setToggleGroup(typeGroup);
        expenseBtn.setToggleGroup(typeGroup);
        expenseBtn.setSelected(true); // 默认支出
        
        // （2）步骤2：选择分类和支付来源

        ComboBox<Category> categoryBox = new ComboBox<>();
        categoryBox.getItems().addAll(dbUtil.getAllCategories());
        categoryBox.setValue(dbUtil.getAllCategories().get(0)); // 默认第一个分类
        
        ComboBox<String> sourceBox = new ComboBox<>();
        sourceBox.getItems().addAll("微信零钱", "支付宝余额", "银行卡", "现金");
        sourceBox.setValue("微信零钱"); // 默认来源
        
        // （3）步骤3：确认按钮
        ButtonType confirmBtn = new ButtonType("确认添加", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(confirmBtn, ButtonType.CANCEL);
        
        // 布局组装
        VBox vbox = new VBox(10);
        vbox.getChildren().addAll(
                new Label("步骤1：选择类型+填写金额"),
                new HBox(10, incomeBtn, expenseBtn, amountField),
                new Label("步骤2：选择分类+支付来源"),
                new HBox(10, categoryBox, sourceBox)
        );
        dialog.getDialogPane().setContent(vbox);
        
        // 确认逻辑
        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == confirmBtn) {
                // 获取用户输入
                double amount = Double.parseDouble(amountField.getText());
                // 收入正，支出负
                if (expenseBtn.isSelected()) amount = -Math.abs(amount);
                
                // 创建交易对象
                Transaction newTrade = new Transaction(
                        UUID.randomUUID().toString(),
                        System.currentTimeMillis(), // 默认当前时间
                        amount,
                        sourceBox.getValue(),
                        "", // 备注可选（可添加输入框扩展）
                        categoryBox.getValue(),
                        new ArrayList<>() // 标签可选（可添加多选框扩展）
                );
                
                // 保存到数据库
                dbUtil.insertTransaction(newTrade);
                return newTrade;
            }
            return null;
        });
        
        // 显示弹窗，刷新首页
        dialog.showAndWait();
        showHomePage();
    }

    // 辅助方法：显示提示弹窗
    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("提示");
        alert.setContentText(message);
        alert.showAndWait();
    }

    // 其他页面（统计、查找、分类管理）实现逻辑类似，省略（可按需扩展）
    private void showStatPage() {  }
    private void showSearchPage() {  }
    private void showCategoryTagPage() {  }

    public static void main(String[] args) {
        launch(args); // 启动JavaFX应用
    }
}