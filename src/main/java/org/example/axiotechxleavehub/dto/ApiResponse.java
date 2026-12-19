package org.example.axiotechxleavehub.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private int code;
    private String message;
    private T data;
    private LocalDateTime timestamp;
    private String path;

    public ApiResponse() {
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public static <T> ApiResponse<T> success(T data, String message) {

        ApiResponse<T> r = new ApiResponse<>();

        r.setCode(200);
        r.setMessage(message);
        r.setData(data);
        r.setTimestamp(LocalDateTime.now());

        return r;
    }

    public static <T> ApiResponse<T> error(int code, String message) {

        ApiResponse<T> r = new ApiResponse<>();

        r.setCode(code);
        r.setMessage(message);
        r.setTimestamp(LocalDateTime.now());

        return r;
    }
}
