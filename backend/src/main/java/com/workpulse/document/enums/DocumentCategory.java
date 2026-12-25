package com.workpulse.document.enums;

public enum DocumentCategory {

    CONTRACT,
    CERTIFICATE,
    DIPLOMA,
    CV,
    IDENTITY,
    OTHER;

    public boolean isManagerVisible() {
        return this != CONTRACT && this != IDENTITY;
    }

}