package com.prism.SQLite;

import lombok.Getter;

public class Field {
    @Getter
    private String name;
    @Getter
    private FieldType type;
    private Boolean isPrimary;
    private Boolean isNotNull;
    
    public Field(String name, FieldType type, Boolean isPrimary, Boolean isNotNull) {
        this.name = name;
        this.type = type;
        this.isPrimary = isPrimary;
        this.isNotNull = isNotNull;
    }
    
    public Boolean getPrimary() {
        return isPrimary;
    }
    
    public Boolean getNotNull() {
        return isNotNull;
    }
}