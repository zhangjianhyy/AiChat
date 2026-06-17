package studio.jiangnan.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import studio.jiangnan.request.ChatRequest;
import studio.jiangnan.response.ApiResponse;
import studio.jiangnan.service.AIService;
import studio.jiangnan.service.CacheService;
import studio.jiangnan.domain.QaHistory;
import studio.jiangnan.repository.QaHistoryRepository;
import studio.jiangnan.repository.UserRepository;
import studio.jiangnan.domain.QaCache;
import studio.jiangnan.repository.QaCacheRepository;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import studio.jiangnan.service.AsyncTaskService;
import studio.jiangnan.service.OllamaService;
import studio.jiangnan.request.DeepSeekRequest;

@RestController
@RequestMapping("/api/chat")
@CrossOrigin(origins = {"http://127.0.0.1:8888", "http://localhost:8888"})
public class ChatMessageController {
    private final AIService aiService;
    private final QaHistoryRepository qaHistoryRepository;
    private final UserRepository userRepository;
    private final CacheService cacheService;
    private final QaCacheRepository qaCacheRepository;
    private final AsyncTaskService asyncTaskService;
    private final OllamaService ollamaService;

    @Autowired
    public ChatMessageController(AIService aiService, QaHistoryRepository qaHistoryRepository, UserRepository userRepository, CacheService cacheService, QaCacheRepository qaCacheRepository, AsyncTaskService asyncTaskService, OllamaService ollamaService) {
        this.aiService = aiService;
        this.qaHistoryRepository = qaHistoryRepository;
        this.userRepository = userRepository;
        this.cacheService = cacheService;
        this.qaCacheRepository = qaCacheRepository;
        this.asyncTaskService = asyncTaskService;
        this.ollamaService = ollamaService;
    }

    @PostMapping("/send")
    public ApiResponse sendMessage(@RequestBody ChatRequest request) {
        try {
            Integer userId = request.getUserId();
            String userQuestion = request.getMessage();
            String sessionId = request.getSessionId();
            Boolean useLocalModel = request.getUseLocalModel();

            if (userId == null || userQuestion == null || userQuestion.trim().isEmpty()) {
                return ApiResponse.fail("用户ID和消息不能为空");
            }

            // 如果没有会话ID，创建新会话
            String finalSessionId = Optional.ofNullable(sessionId)
                .filter(id -> !id.trim().isEmpty())
                .orElseGet(this::generateSessionId);

            // 验证会话ID的有效性
            if (finalSessionId == null || finalSessionId.trim().isEmpty()) {
                System.err.println("错误: 无法生成有效的会话ID");
                return ApiResponse.fail("无法创建有效的会话ID");
            }

            System.out.println("用户提问: " + userQuestion);
            String aiResponse;
            if (Boolean.TRUE.equals(useLocalModel)) {
                aiResponse = ollamaService.chatWithOllama(null, userQuestion);
            } else {
                aiResponse = aiService.getAIResponseWithCache(userQuestion, buildContextFromDatabase(userId, finalSessionId, userQuestion), finalSessionId);
            }
            System.out.println("AI回复: " + (aiResponse != null ? aiResponse.substring(0, Math.min(aiResponse.length(), 100)) : "null") + "...");

            // 保存到历史表（异步）
            QaHistory qa = new QaHistory();
            qa.setUserId(userId);
            qa.setSessionId(finalSessionId);
            qa.setQuestion(userQuestion);
            qa.setAnswer(aiResponse);
            qa.setAskTime(LocalDateTime.now());
            qaHistoryRepository.save(qa);

            // 保存到会话缓存（带验证）
            QaCache savedCache = cacheService.saveSessionCache(userQuestion, aiResponse, finalSessionId);
            if (savedCache == null) {
                System.err.println("警告: 缓存保存失败，但消息处理继续");
            } else {
                System.out.println("缓存保存成功，缓存ID: " + savedCache.getId());
            }

            Map<String, Object> data = new HashMap<>();
            data.put("response", aiResponse);
            data.put("sessionId", finalSessionId);
            return ApiResponse.success("回复成功", data);
        } catch (Exception e) {
            return ApiResponse.fail("处理消息时发生错误: " + e.getMessage());
        }
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> streamChat(@RequestBody ChatRequest request) {
        Integer userId = request.getUserId();
        String userQuestion = request.getMessage();
        String sessionId = request.getSessionId();
        Boolean useLocalModel = request.getUseLocalModel();
        if (userId == null || userQuestion == null || userQuestion.trim().isEmpty()) {
            return Flux.just("用户ID和消息不能为空");
        }
        String finalSessionId = Optional.ofNullable(sessionId)
                .filter(id -> !id.trim().isEmpty())
                .orElseGet(this::generateSessionId);
        StringBuilder aiResponseBuilder = new StringBuilder();
        Flux<String> responseFlux;
        if (Boolean.TRUE.equals(useLocalModel)) {
            responseFlux = ollamaService.streamChatWithOllama(null, userQuestion);
        } else {
            responseFlux = aiService.streamAIResponseWithCache(userQuestion, buildContextFromDatabase(userId, finalSessionId, userQuestion), finalSessionId);
        }
        return responseFlux.doOnNext(aiResponseBuilder::append)
            .doOnComplete(() -> {
                String aiResponse = aiResponseBuilder.toString();
                QaHistory qa = new QaHistory();
                qa.setUserId(userId);
                qa.setSessionId(finalSessionId);
                qa.setQuestion(userQuestion);
                qa.setAnswer(aiResponse);
                qa.setAskTime(LocalDateTime.now());
                qaHistoryRepository.save(qa);
                cacheService.saveSessionCache(userQuestion, aiResponse, finalSessionId);
            });
    }

    /**
     * 直接写入自定义问答到历史和缓存（不经过AI）
     */
    @PostMapping("/save-qa")
    public ApiResponse saveQaDirect(@RequestBody Map<String, Object> request) {
        try {
            Integer userId = request.containsKey("userId") ? Integer.valueOf(request.get("userId").toString()) : null;
            String question = (String) request.get("question");
            String answer = (String) request.get("answer");
            String sessionId = (String) request.get("sessionId");
            if (userId == null || question == null || answer == null || sessionId == null) {
                return ApiResponse.fail("参数不完整");
            }
            QaHistory qa = new QaHistory();
            qa.setUserId(userId);
            qa.setSessionId(sessionId);
            qa.setQuestion(question);
            qa.setAnswer(answer);
            qa.setAskTime(java.time.LocalDateTime.now());
            qaHistoryRepository.save(qa);
            cacheService.saveSessionCache(question, answer, sessionId);
            return ApiResponse.success("自定义问答保存成功", null);
        } catch (Exception e) {
            return ApiResponse.fail("保存自定义问答失败: " + e.getMessage());
        }
    }

    // 依赖的私有方法暂时复制，后续可统一提取
    private String generateSessionId() {
        return UUID.randomUUID().toString();
    }

    private List<DeepSeekRequest.Message> buildContextFromDatabase(Integer userId, String sessionId, String currentQuestion) {
        List<DeepSeekRequest.Message> messages = new ArrayList<>();
        try {
            // 获取当前会话的最近5条历史记录
            List<QaHistory> sessionHistory = qaHistoryRepository.findByUserIdAndSessionIdOrderByAskTimeAsc(userId, sessionId);
            int fromIndex = Math.max(0, sessionHistory.size() - 5);
            List<QaHistory> recentHistory = sessionHistory.subList(fromIndex, sessionHistory.size());
            for (QaHistory qa : recentHistory) {
                if (qa.getQuestion() == null) continue;
                messages.add(new DeepSeekRequest.Message("user", qa.getQuestion()));
                messages.add(new DeepSeekRequest.Message("assistant", qa.getAnswer()));
            }
        } catch (Exception e) {
            // ignore, fallback to only current question
        }
        // 添加系统提示（包含当前日期）
        java.time.LocalDate today = java.time.LocalDate.now();
        String systemPrompt = String.format(
            "你是一个专业的智能客服，请用简洁、礼貌的语言回答用户问题。" +
            "今天的日期是 %s。" +
            "如果你不知道答案，请回复\u201c很抱歉，我暂时无法回答您的问题\u201d。" +
            "用户提出相同问题时，请回复相同答案。",
            today.toString()
        );
        messages.add(new DeepSeekRequest.Message("system", systemPrompt));
        messages.add(new DeepSeekRequest.Message("user", currentQuestion));
        return messages;
    }
} 