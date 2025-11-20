package com.example;

// 分类实体：对应UML的Category，支持预定义+自定义
public class Category {
    private int categoryId;
    private String name; // 如“餐饮美食”“薪资收入”
    private boolean isDefault; // 预定义分类不可删除

    public Category(int categoryId, String name, boolean isDefault) {
        this.categoryId = categoryId;
        this.name = name;
        this.isDefault = isDefault;
    }

    // 修复：实现getName方法
    public String getName() {
        return name;
    }

    // 添加必要的Getter
    public int getCategoryId() {
        return categoryId;
    }

    public boolean isDefault() {
        return isDefault;
    }

    public String toString() {
        return this.name; // 直接返回名称，ComboBox会显示这个值
    }
}