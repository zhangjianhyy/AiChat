package studio.jiangnan.service;

import reactor.core.publisher.Flux;
import studio.jiangnan.request.DeepSeekRequest;
import java.util.List;

public interface AIService {
    String getAIResponse(List<DeepSeekRequest.Message> messages);
    
    /**
     * 带缓存的AI响应方法
     */
    String getAIResponseWithCache(String question, List<DeepSeekRequest.Message> messages, String sessionId);

    /**
     * 流式AI响应方法
     */
    Flux<String> streamAIResponseWithCache(String question, List<DeepSeekRequest.Message> messages, String sessionId);
}