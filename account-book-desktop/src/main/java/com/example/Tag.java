package com.example;

// 标签实体：对应UML的Tag
public class Tag {
    private int tagId;
    private String name; // 如“通勤”“聚餐”

    public Tag(int tagId, String name) {
        this.tagId = tagId;
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public int getTagId()
    {
        return tagId;
    }
    // Getter/Setter省略
}