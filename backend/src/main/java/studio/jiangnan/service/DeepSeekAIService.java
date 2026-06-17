package studio.jiangnan.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import studio.jiangnan.request.DeepSeekRequest;
import studio.jiangnan.response.DeepSeekResponse;
import studio.jiangnan.domain.QaCache;
import studio.jiangnan.domain.Knowledge;
import studio.jiangnan.repository.KnowledgeRepository;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class DeepSeekAIService implements AIService {

    @Value("${deepseek.api.key}")
    private String apiKey;

    @Value("${deepseek.api.url}")
    private String apiUrl;

    @Value("${deepseek.model}")
    private String model;

    private final RestTemplate restTemplate;
    private final CacheService cacheService;
    private final KnowledgeRepository knowledgeRepository;

    private static final ObjectMapper mapper = new ObjectMapper();
    private WebClient webClient;

    @Autowired
    public void setWebClientBuilder(org.springframework.web.reactive.function.client.WebClient.Builder builder) {
        this.webClient = builder.build();
    }

    public DeepSeekAIService(RestTemplate restTemplate, CacheService cacheService, KnowledgeRepository knowledgeRepository) {
        this.restTemplate = restTemplate;
        this.cacheService = cacheService;
        this.knowledgeRepository = knowledgeRepository;
    }

    @Override
    public String getAIResponse(List<DeepSeekRequest.Message> messages) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        headers.set("Authorization", "Bearer " + apiKey);
        DeepSeekRequest request = new DeepSeekRequest();
        request.setModel(model);
        request.setMessages(messages.toArray(new DeepSeekRequest.Message[0]));
        HttpEntity<DeepSeekRequest> entity = new HttpEntity<>(request, headers);
        ResponseEntity<DeepSeekResponse> response = restTemplate.exchange(
                apiUrl, HttpMethod.POST, entity, DeepSeekResponse.class);
        return Optional.ofNullable(response.getBody())
                .map(DeepSeekResponse::getFirstChoiceContent)
                .orElse("很抱歉，我暂时无法回答您的问题。");
    }

    @Override
    public String getAIResponseWithCache(String question, List<DeepSeekRequest.Message> messages, String sessionId) {
        Optional<String> sessionCacheResult = sessionId != null ? findSessionCache(question, sessionId) : Optional.empty();
        Optional<String> globalCacheResult = sessionCacheResult.isPresent()
                ? sessionCacheResult
                : findGlobalCache(question);
        Optional<String> knowledgeResult = globalCacheResult.isPresent()
                ? globalCacheResult
                : findKnowledgeAnswer(question);
        Optional<String> fuzzyResult = knowledgeResult.isPresent()
                ? knowledgeResult
                : findFuzzyKnowledgeMatch(question);
        return fuzzyResult
                .orElseGet(() -> callAIService(messages).orElse("很抱歉，我暂时无法回答您的问题。"));
    }

    @Override
    public Flux<String> streamAIResponseWithCache(String question, List<DeepSeekRequest.Message> messages, String sessionId) {
        Optional<String> sessionCacheResult = sessionId != null ? findSessionCache(question, sessionId) : Optional.empty();
        Optional<String> globalCacheResult = sessionCacheResult.isPresent()
                ? sessionCacheResult
                : findGlobalCache(question);
        Optional<String> knowledgeResult = globalCacheResult.isPresent()
                ? globalCacheResult
                : findKnowledgeAnswer(question);
        Optional<String> fuzzyResult = knowledgeResult.isPresent()
                ? knowledgeResult
                : findFuzzyKnowledgeMatch(question);
        if (fuzzyResult.isPresent()) {
            return Flux.just(fuzzyResult.get());
        }
        DeepSeekRequest request = new DeepSeekRequest();
        request.setModel(model);
        request.setMessages(messages.toArray(new DeepSeekRequest.Message[0]));
        request.setStream(true);
        String url = apiUrl;
        return webClient.post()
                .uri(url)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToFlux(String.class)
                .flatMap(chunk -> {
                    String data = chunk.trim();
                    if (data.startsWith("data:")) {
                        data = data.substring(5).trim();
                    }
                    if ("[DONE]".equals(data)) {
                        return Flux.empty();
                    }
                    try {
                        JsonNode node = mapper.readTree(data);
                        JsonNode choices = node.get("choices");
                        if (choices != null && choices.isArray() && choices.size() > 0) {
                            JsonNode delta = choices.get(0).get("delta");
                            if (delta != null && delta.has("content")) {
                                String content = delta.get("content").asText();
                                return Flux.just(content);
                            }
                        }
                    } catch (Exception e) {
                        // 忽略解析异常
                    }
                    return Flux.empty();
                });
    }

    /**
     * 从会话缓存中查找答案
     */
    private Optional<String> findSessionCache(String question, String sessionId) {
        // 先精确命中
        List<QaCache> sessionCaches = cacheService.findBySessionId(sessionId);
        Optional<QaCache> exact = sessionCaches.stream()
                .filter(cache -> cache.getQuestion().equals(question))
                .findFirst();
        if (exact.isPresent()) {
            System.out.println("会话缓存精确命中: " + question + " (会话: " + sessionId + ")");
            cacheService.incrementAccessCount(exact.get());
            return Optional.ofNullable(exact.get().getAnswer());
        }
        // 再模糊命中
        if (cacheService instanceof studio.jiangnan.service.impl.CacheServiceImpl) {
            Optional<studio.jiangnan.domain.QaCache> fuzzy = ((studio.jiangnan.service.impl.CacheServiceImpl) cacheService)
                .findSessionCacheFuzzy(question, sessionId);
            if (fuzzy.isPresent()) {
                System.out.println("会话缓存模糊命中: " + question + " (会话: " + sessionId + ")");
                cacheService.incrementAccessCount(fuzzy.get());
                return Optional.ofNullable(fuzzy.get().getAnswer());
            }
        }
        return Optional.empty();
    }

    /**
     * 从全局缓存中查找答案
     */
    private Optional<String> findGlobalCache(String question) {
        return cacheService.findByQuestion(question).stream()
                .max((a, b) -> Integer.compare(a.getAccessCount(), b.getAccessCount()))
                .map(cache -> {
                    System.out.println("全局缓存命中: " + question + " (选择缓存ID: " + cache.getId() + ")");
                    cacheService.incrementAccessCount(cache);
                    return cache.getAnswer();
                });
    }

    /**
     * 从知识库中查找精确匹配
     */
    private Optional<String> findKnowledgeAnswer(String question) {
        return knowledgeRepository.findByQuestion(question)
                .map(knowledge -> {
                    System.out.println("知识库精确命中: " + question);
                    return knowledge.getAnswer();
                });
    }

    /**
     * 从知识库中查找模糊匹配
     */
    private Optional<String> findFuzzyKnowledgeMatch(String question) {
        return knowledgeRepository.findByQuestionContaining(question).stream()
                .findFirst()
                .map(knowledge -> {
                    System.out.println("知识库模糊命中: " + question + " -> " + knowledge.getQuestion());
                    return knowledge.getAnswer();
                });
    }

    /**
     * 调用AI服务
     */
    private Optional<String> callAIService(List<DeepSeekRequest.Message> messages) {
        System.out.println("缓存和知识库都未命中，调用AI服务: " + messages);
        return Optional.of(getAIResponse(messages));
    }

    /**
     * 从上下文中提取会话ID - 使用Optional优化
     */
    private Optional<String> extractSessionIdFromContext(String context) {
        return Optional.ofNullable(context)
                .filter(ctx -> !ctx.isEmpty())
                .filter(ctx -> ctx.contains("sessionId:"))
                .map(ctx -> {
                    int start = ctx.indexOf("sessionId:") + 10;
                    int end = ctx.indexOf("\n", start);
                    if (end == -1) {
                        end = ctx.length();
                    }
                    return ctx.substring(start, end).trim();
                });
    }

    private String extractSessionIdFromMessages(List<DeepSeekRequest.Message> messages) {
        // 假设每条历史都带sessionId，实际可根据业务调整
        // 这里只取最后一条assistant消息的sessionId
        // 如需更精确可扩展Message结构
        return null;
    }
}