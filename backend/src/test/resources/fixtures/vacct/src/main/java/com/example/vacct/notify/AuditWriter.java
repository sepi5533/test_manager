package com.example.vacct.notify;

public interface AuditWriter {
    void write(String action, String key);
}
