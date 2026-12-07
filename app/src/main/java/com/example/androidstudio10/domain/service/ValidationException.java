package com.example.androidstudio10.domain.service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Ngoại lệ chứa lỗi nhập liệu theo từng trường để hiển thị ngay cạnh ô bị sai (SF-01).
 */
public class ValidationException extends RuntimeException {
    private final Map<String, String> fieldErrors;

    public ValidationException(Map<String, String> fieldErrors) {
        super("Dữ liệu nhập không hợp lệ");
        this.fieldErrors = Collections.unmodifiableMap(new LinkedHashMap<>(fieldErrors));
    }

    public ValidationException(String field, String message) {
        super(message);
        Map<String, String> map = new LinkedHashMap<>();
        map.put(field, message);
        this.fieldErrors = Collections.unmodifiableMap(map);
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }

    public String getError(String field) {
        return fieldErrors.get(field);
    }
}
