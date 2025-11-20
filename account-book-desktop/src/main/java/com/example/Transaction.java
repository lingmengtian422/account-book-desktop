package com.example;

import java.util.List;

// 核心实体类：对应UML的Transaction，存储单条交易信息
public class Transaction {
    private String transactionId; // 唯一ID（UUID生成）
    private long tradeTime; // 时间戳（默认当前，可修改）
    private double amount; // 金额（正数=收入，负数=支出）
    private String paymentSource; // 支付来源（如“微信零钱”）
    private String remark; // 备注（可选）
    private Category category; // 多对一：关联分类（UML关系）
    private List<Tag> tags; // 多对多：关联标签（UML关系）
    boolean isDeleted; // 软删除

    // 全参构造
    public Transaction(String transactionId, long tradeTime, double amount, String paymentSource, String remark, Category category, List<Tag> tags) {
        this.transactionId = transactionId;
        this.tradeTime = tradeTime;
        this.amount = amount;
        this.paymentSource = paymentSource;
        this.remark = remark;
        this.category = category;
        this.tags = tags;
        this.isDeleted = false;
    }

    // 补充：添加setDeleted方法（DBUtil中需要调用）
    public void setDeleted(boolean deleted) {
        isDeleted = deleted;
    }

    // 已有的Getter保持不变
    public long getTradeTime() { return this.tradeTime; }
    public String getTransactionId() { return this.transactionId; }
    public double getAmount() { return this.amount; }
    public Category getCategory() { return category; }
    public String getPaymentSource() { return paymentSource; }
    public String getRemark() { return remark; }
    public List<Tag> getTags() { return tags; }

    public void setAmount(double newAmount) {
        amount = newAmount;
        return;
    }

    public void setCategory(Category value) {
        category = value;
        return;
    }
}