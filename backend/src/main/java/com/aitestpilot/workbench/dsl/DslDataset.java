package com.aitestpilot.workbench.dsl;

public class DslDataset {

    private String name;
    private int rowCount;
    private String owner;

    public DslDataset() {
    }

    public DslDataset(String name, int rowCount, String owner) {
        this.name = name;
        this.rowCount = rowCount;
        this.owner = owner;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getRowCount() {
        return rowCount;
    }

    public void setRowCount(int rowCount) {
        this.rowCount = rowCount;
    }

    public String getOwner() {
        return owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
    }
}
