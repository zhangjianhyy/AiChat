package studio.jiangnan.request;

public class ChatRequest {
    private String message;
    private Integer userId;
    private String sessionId;
    private Boolean useLocalModel; // 新增字段

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public Boolean getUseLocalModel() {
        return useLocalModel;
    }

    public void setUseLocalModel(Boolean useLocalModel) {
        this.useLocalModel = useLocalModel;
    }
}