package com.cereal_management.dto;

import java.util.ArrayList;
import java.util.List;

public class StorageLocationTreeNode {

    private Long id;
    private String code;
    private String name;
    private String type;
    private String status;
    private Integer capacity;
    private List<StorageLocationTreeNode> children = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public List<StorageLocationTreeNode> getChildren() {
        return children;
    }

    public void setChildren(List<StorageLocationTreeNode> children) {
        this.children = children;
    }
}
