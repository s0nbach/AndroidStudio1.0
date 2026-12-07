package com.example.androidstudio10.domain.service;

/**
 * Ngoại lệ vi phạm quy tắc nghiệp vụ hoặc phân quyền.
 */
public class BusinessException extends RuntimeException {
    private final String code;

    public BusinessException(String message) {
        this("BUSINESS_ERROR", message);
    }

    public BusinessException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
