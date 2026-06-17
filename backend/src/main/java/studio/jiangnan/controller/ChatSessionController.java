package studio.jiangnan.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import studio.jiangnan.response.ApiResponse;
import studio.jiangnan.service.CacheService;
import studio.jiangnan.domain.QaHistory;
import studio.jiangnan.repository.QaHistoryRepository;
import studio.jiangnan.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/chat")
@CrossOrigin(origins = {"http://127.0.0.1:8888", "http://localhost:8888"})
public class ChatSessionController {
    private final QaHistoryRepository qaHistoryRepository;
    private final UserRepository userRepository;
    private final CacheService cacheService;

    @Autowired
    public ChatSessionController(QaHistoryRepository qaHistoryRepository, UserRepository userRepository, CacheService cacheService) {
        this.qaHistoryRepository = qaHistoryRepository;
        this.userRepository = userRepository;
        this.cacheService = cacheService;
    }

    @GetMapping("/sessions")
    public ApiResponse getUserSessions(@RequestParam Integer userId) {
        try {
            if (userId == null) {
                return ApiResponse.fail("用户ID不能为空");
            }
            List<String> sessionIds = qaHistoryRepository.findSessionIdsByUserId(userId);
            List<Map<String, Object>> sessions = new ArrayList<>();
            if (sessionIds.isEmpty()) {
                String newSessionId = generateSessionId();
                Map<String, Object> newSession = new HashMap<>();
                newSession.put("sessionId", newSessionId);
                newSession.put("title", "新会话");
                newSession.put("lastMessageTime", java.time.LocalDateTime.now());
                newSession.put("messageCount", 0);
                sessions.add(newSession);
                Map<String, Object> data = new HashMap<>();
                data.put("sessions", sessions);
                return ApiResponse.success("会话列表获取成功", data);
            }
            sessions = sessionIds.stream()
                .map(sessionId -> {
                    try {
                        List<QaHistory> sessionHistory = qaHistoryRepository.findByUserIdAndSessionIdOrderByAskTimeAsc(userId, sessionId);
                        String title = generateSessionTitle(sessionHistory);
                        java.time.LocalDateTime lastMessageTime = sessionHistory.stream()
                            .map(QaHistory::getAskTime)
                            .max(java.time.LocalDateTime::compareTo)
                            .orElse(java.time.LocalDateTime.now());
                        Map<String, Object> session = new HashMap<>();
                        session.put("sessionId", sessionId);
                        session.put("title", title);
                        session.put("lastMessageTime", lastMessageTime);
                        session.put("messageCount", sessionHistory.size());
                        return session;
                    } catch (Exception e) {
                        Map<String, Object> defaultSession = new HashMap<>();
                        defaultSession.put("sessionId", sessionId);
                        defaultSession.put("title", "会话");
                        defaultSession.put("lastMessageTime", java.time.LocalDateTime.now());
                        defaultSession.put("messageCount", 0);
                        return defaultSession;
                    }
                })
                .collect(java.util.stream.Collectors.toList());
            Map<String, Object> data = new HashMap<>();
            data.put("sessions", sessions);
            return ApiResponse.success("会话列表获取成功", data);
        } catch (Exception e) {
            String newSessionId = generateSessionId();
            Map<String, Object> newSession = new HashMap<>();
            newSession.put("sessionId", newSessionId);
            newSession.put("title", "新会话");
            newSession.put("lastMessageTime", java.time.LocalDateTime.now());
            newSession.put("messageCount", 0);
            Map<String, Object> data = new HashMap<>();
            data.put("sessions", java.util.Arrays.asList(newSession));
            return ApiResponse.success("会话列表获取成功", data);
        }
    }

    @GetMapping("/session")
    public ApiResponse getSessionHistory(@RequestParam Integer userId, @RequestParam String sessionId) {
        try {
            if (userId == null || sessionId == null) {
                return ApiResponse.fail("用户ID和会话ID不能为空");
            }
            List<QaHistory> sessionHistory = qaHistoryRepository.findByUserIdAndSessionIdOrderByAskTimeAsc(userId, sessionId);
            Map<String, Object> data = new HashMap<>();
            data.put("history", sessionHistory);
            data.put("sessionId", sessionId);
            return ApiResponse.success("会话历史获取成功", data);
        } catch (Exception e) {
            return ApiResponse.fail("获取会话历史时发生错误: " + e.getMessage());
        }
    }

    @PostMapping("/new-session")
    public ApiResponse createNewSession(@RequestParam Integer userId) {
        try {
            if (userId == null) {
                return ApiResponse.fail("用户ID不能为空");
            }
            String sessionId = generateSessionId();
            Map<String, Object> data = new HashMap<>();
            data.put("sessionId", sessionId);
            return ApiResponse.success("新会话创建成功", data);
        } catch (Exception e) {
            return ApiResponse.fail("创建新会话时发生错误: " + e.getMessage());
        }
    }

    @PostMapping("/switch-session")
    public ApiResponse switchSession(@RequestParam Integer userId, @RequestParam String sessionId) {
        try {
            if (userId == null || sessionId == null) {
                return ApiResponse.fail("用户ID和会话ID不能为空");
            }
            List<QaHistory> sessionHistory = qaHistoryRepository.findByUserIdAndSessionIdOrderByAskTimeAsc(userId, sessionId);
            cacheService.importSessionHistory(sessionId, sessionHistory);
            Map<String, Object> data = new HashMap<>();
            data.put("sessionId", sessionId);
            data.put("messageCount", sessionHistory.size());
            data.put("message", "会话切换成功，已导入 " + sessionHistory.size() + " 条历史记录到缓存");
            return ApiResponse.success("会话切换成功", data);
        } catch (Exception e) {
            return ApiResponse.fail("切换会话时发生错误: " + e.getMessage());
        }
    }

    // 依赖的私有方法暂时复制，后续可统一提取
    private String generateSessionId() {
        return UUID.randomUUID().toString();
    }

    private String generateSessionTitle(List<QaHistory> sessionHistory) {
        if (sessionHistory == null || sessionHistory.size() < 2) return "新会话";
        String secondQuestion = sessionHistory.get(1).getQuestion();
        if (secondQuestion == null || secondQuestion.trim().isEmpty()) return "新会话";
        String title = secondQuestion.trim();
        return title.length() > 20 ? title.substring(0, 20) + "..." : title;
    }
} 