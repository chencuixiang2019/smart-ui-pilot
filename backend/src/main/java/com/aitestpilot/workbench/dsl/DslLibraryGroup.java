package com.aitestpilot.workbench.dsl;

import java.util.ArrayList;
import java.util.List;

public class DslLibraryGroup {

    private String group;
    private String title;
    private List<DslLibraryItem> items = new ArrayList<DslLibraryItem>();

    public DslLibraryGroup() {
    }

    public DslLibraryGroup(String group, String title, List<DslLibraryItem> items) {
        this.group = group;
        this.title = title;
        this.items = items;
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public List<DslLibraryItem> getItems() {
        return items;
    }

    public void setItems(List<DslLibraryItem> items) {
        this.items = items;
    }
}
