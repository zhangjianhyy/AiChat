package studio.jiangnan.response;

import java.util.Map;

public class ApiResponse {
    private final boolean success;
    private final String message;
    private final Map<String, Object> data;

    public ApiResponse(boolean success, String message, Map<String, Object> data) {
        this.success = success;
        this.message = message;
        this.data = data;
    }

    public static ApiResponse success(String message, Map<String, Object> data) {
        return new ApiResponse(true, message, data);
    }
    public static ApiResponse fail(String message) {
        return new ApiResponse(false, message, null);
    }

    public boolean isSuccess() {
        return success;
    }
    public String getMessage() {
        return message;
    }
    public Map<String, Object> getData() {
        return data;
    }
}
