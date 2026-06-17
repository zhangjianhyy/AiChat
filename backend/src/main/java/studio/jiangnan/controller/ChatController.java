package studio.jiangnan.controller;

import lombok.var;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;
import studio.jiangnan.request.ChatRequest;
import studio.jiangnan.response.ApiResponse;
import studio.jiangnan.service.AIService;
import studio.jiangnan.service.CacheService;
import studio.jiangnan.domain.QaHistory;
import studio.jiangnan.repository.QaHistoryRepository;
import studio.jiangnan.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.UUID;
import java.util.Optional;
import java.util.stream.Collectors;
import studio.jiangnan.domain.QaCache;
import studio.jiangnan.repository.QaCacheRepository;

@RestController
@RequestMapping("/api/chat")
@CrossOrigin(origins = {"http://127.0.0.1:8888", "http://localhost:8888"})
public class ChatController {
    private final AIService aiService;
    private final QaHistoryRepository qaHistoryRepository;
    private final UserRepository userRepository;
    private final CacheService cacheService;
    private final QaCacheRepository qaCacheRepository;

    @Autowired
    public ChatController(AIService aiService, QaHistoryRepository qaHistoryRepository, UserRepository userRepository, CacheService cacheService, QaCacheRepository qaCacheRepository) {
        this.aiService = aiService;
        this.qaHistoryRepository = qaHistoryRepository;
        this.userRepository = userRepository;
        this.cacheService = cacheService;
        this.qaCacheRepository = qaCacheRepository;
    }

    // 已迁移方法删除：sendMessage、getUserSessions、getSessionHistory、createNewSession、switchSession 及其依赖私有方法

    // ========== 缓存管理、历史记录相关接口及方法保留 ==========

    @PostMapping("/clear-session-cache")
    public ApiResponse clearSessionCache(@RequestParam String sessionId) {
        try {
            if (sessionId == null || sessionId.trim().isEmpty()) {
                System.err.println("清除缓存失败: 会话ID为空");
                return ApiResponse.fail("会话ID不能为空");
            }
            
            System.out.println("=== 开始清除会话缓存 ===");
            System.out.println("会话ID: " + sessionId);
            
            // 先检查是否存在该会话的缓存
            List<QaCache> existingCaches = cacheService.findBySessionId(sessionId);
            System.out.println("找到会话 " + sessionId + " 的缓存数量: " + existingCaches.size());
            
            if (!existingCaches.isEmpty()) {
                System.out.println("缓存详情:");
                existingCaches.stream()
                    .map(cache -> "  - 问题: " + cache.getQuestion().substring(0, Math.min(50, cache.getQuestion().length())) + "...")
                    .forEach(System.out::println);
            }
            
            // 执行删除操作
            cacheService.deleteBySessionId(sessionId);
            
            // 验证删除结果
            List<QaCache> remainingCaches = cacheService.findBySessionId(sessionId);
            System.out.println("删除后剩余缓存数量: " + remainingCaches.size());
            
            Map<String, Object> data = new HashMap<>();
            data.put("sessionId", sessionId);
            data.put("deletedCount", existingCaches.size());
            data.put("remainingCount", remainingCaches.size());
            data.put("message", "会话缓存已清除，共删除 " + existingCaches.size() + " 条记录");
            
            System.out.println("=== 缓存清除完成 ===");
            return ApiResponse.success("会话缓存清除成功", data);
        } catch (Exception e) {
            System.err.println("清除会话缓存失败: " + e.getMessage());
            e.printStackTrace();
            return ApiResponse.fail("清除会话缓存失败: " + e.getMessage());
        }
    }

    @PostMapping("/clear-all-session-caches")
    public ApiResponse clearAllSessionCaches(@RequestParam Integer userId) {
        try {
            if (userId == null) {
                return ApiResponse.fail("用户ID不能为空");
            }
            
            System.out.println("开始清除用户 " + userId + " 的所有会话缓存");
            
            // 获取用户的所有会话ID
            List<String> sessionIds = qaHistoryRepository.findSessionIdsByUserId(userId);
            int totalDeleted = 0;
            
            for (String sessionId : sessionIds) {
                try {
                    List<QaCache> sessionCaches = cacheService.findBySessionId(sessionId);
                    if (!sessionCaches.isEmpty()) {
                        cacheService.deleteBySessionId(sessionId);
                        totalDeleted += sessionCaches.size();
                        System.out.println("已清除会话 " + sessionId + " 的缓存，共 " + sessionCaches.size() + " 条记录");
                    }
                } catch (Exception e) {
                    System.err.println("清除会话 " + sessionId + " 缓存失败: " + e.getMessage());
                }
            }
            
            Map<String, Object> data = new HashMap<>();
            data.put("userId", userId);
            data.put("sessionCount", sessionIds.size());
            data.put("totalDeleted", totalDeleted);
            data.put("message", "已清除用户所有会话缓存，共删除 " + totalDeleted + " 条记录");
            return ApiResponse.success("所有会话缓存清除成功", data);
        } catch (Exception e) {
            System.err.println("清除所有会话缓存时发生错误: " + e.getMessage());
            e.printStackTrace();
            return ApiResponse.fail("清除所有会话缓存时发生错误: " + e.getMessage());
        }
    }

    @PostMapping("/clear-other-session-caches")
    public ApiResponse clearOtherSessionCaches(@RequestParam String currentSessionId, @RequestParam String targetSessionId) {
        try {
            if (currentSessionId == null || currentSessionId.trim().isEmpty()) {
                System.err.println("删除缓存失败: 当前会话ID为空");
                return ApiResponse.fail("当前会话ID不能为空");
            }
            
            System.out.println("=== 删除与当前会话ID不符的缓存 ===");
            System.out.println("当前会话ID: " + currentSessionId);
            System.out.println("目标会话ID: " + targetSessionId);
            
            // 先统计要删除的缓存数量
            List<QaCache> allCaches = qaCacheRepository.findAll();
            int totalCaches = allCaches.size();
            int currentSessionCaches = 0;
            List<String> otherSessionIds = new ArrayList<>();
            
            for (QaCache cache : allCaches) {
                if (cache.getSessionId() != null) {
                    if (cache.getSessionId().equals(currentSessionId)) {
                        currentSessionCaches++;
                    } else {
                        if (!otherSessionIds.contains(cache.getSessionId())) {
                            otherSessionIds.add(cache.getSessionId());
                        }
                    }
                }
            }
            
            System.out.println("总缓存数量: " + totalCaches);
            System.out.println("当前会话缓存数量: " + currentSessionCaches);
            System.out.println("其他会话数量: " + otherSessionIds.size());
            
            // 使用服务方法删除与当前会话ID不符的缓存
            cacheService.deleteBySessionIdNot(currentSessionId);
            
            // 验证删除结果
            List<QaCache> remainingCaches = qaCacheRepository.findAll();
            int remainingCount = remainingCaches.size();
            int deletedCount = totalCaches - remainingCount;
            
            System.out.println("删除完成，共删除 " + deletedCount + " 条缓存记录");
            System.out.println("剩余缓存数量: " + remainingCount);
            System.out.println("=== 删除与当前会话ID不符的缓存完成 ===");
            
            Map<String, Object> data = new HashMap<>();
            data.put("currentSessionId", currentSessionId);
            data.put("targetSessionId", targetSessionId);
            data.put("deletedCount", deletedCount);
            data.put("deletedSessionCount", otherSessionIds.size());
            data.put("deletedSessionIds", otherSessionIds);
            data.put("remainingCount", remainingCount);
            data.put("message", "已删除与当前会话ID不符的缓存，共删除 " + deletedCount + " 条记录");
            
            return ApiResponse.success("删除与当前会话ID不符的缓存成功", data);
        } catch (Exception e) {
            System.err.println("删除与当前会话ID不符的缓存时发生错误: " + e.getMessage());
            e.printStackTrace();
            return ApiResponse.fail("删除与当前会话ID不符的缓存时发生错误: " + e.getMessage());
        }
    }

    @PostMapping("/clear-empty-session-caches")
    public ApiResponse clearEmptySessionCaches() {
        try {
            System.out.println("=== 手动清理空会话ID缓存 ===");
            
            // 先统计空会话ID的缓存数量
            List<QaCache> allCaches = qaCacheRepository.findAll();
            int totalCaches = allCaches.size();
            int emptySessionCaches = 0;
            
            for (QaCache cache : allCaches) {
                if (cache.getSessionId() == null || cache.getSessionId().trim().isEmpty()) {
                    emptySessionCaches++;
                }
            }
            
            System.out.println("总缓存数量: " + totalCaches);
            System.out.println("空会话ID缓存数量: " + emptySessionCaches);
            
            if (emptySessionCaches > 0) {
                // 执行清理操作
                cacheService.deleteEmptySessionIdCaches();
                
                // 验证清理结果
                List<QaCache> remainingCaches = qaCacheRepository.findAll();
                int remainingCount = remainingCaches.size();
                int actualDeleted = totalCaches - remainingCount;
                
                System.out.println("清理完成，共删除 " + actualDeleted + " 条空会话ID缓存记录");
                System.out.println("剩余缓存数量: " + remainingCount);
                System.out.println("=== 手动清理空会话ID缓存完成 ===");
                
                Map<String, Object> data = new HashMap<>();
                data.put("totalCaches", totalCaches);
                data.put("emptySessionCaches", emptySessionCaches);
                data.put("deletedCount", actualDeleted);
                data.put("remainingCount", remainingCount);
                data.put("message", "已清理空会话ID缓存，共删除 " + actualDeleted + " 条记录");
                
                return ApiResponse.success("空会话ID缓存清理成功", data);
            } else {
                System.out.println("没有发现空会话ID的缓存");
                System.out.println("=== 手动清理空会话ID缓存完成 ===");
                
                Map<String, Object> data = new HashMap<>();
                data.put("totalCaches", totalCaches);
                data.put("emptySessionCaches", 0);
                data.put("deletedCount", 0);
                data.put("remainingCount", totalCaches);
                data.put("message", "没有发现空会话ID的缓存");
                
                return ApiResponse.success("没有发现空会话ID的缓存", data);
            }
        } catch (Exception e) {
            System.err.println("清理空会话ID缓存时发生错误: " + e.getMessage());
            e.printStackTrace();
            return ApiResponse.fail("清理空会话ID缓存时发生错误: " + e.getMessage());
        }
    }

    @PostMapping("/clear-duplicate-caches")
    public ApiResponse clearDuplicateCaches() {
        try {
            System.out.println("=== 手动清理重复缓存 ===");
            
            // 先统计重复缓存的情况
            List<QaCache> allCaches = qaCacheRepository.findAll();
            int totalCaches = allCaches.size();
            
            // 按问题分组统计
            Map<String, List<QaCache>> questionGroups = allCaches.stream()
                .collect(java.util.stream.Collectors.groupingBy(QaCache::getQuestion));
            
            int duplicateGroups = 0;
            int totalDuplicates = 0;
            
            for (Map.Entry<String, List<QaCache>> entry : questionGroups.entrySet()) {
                List<QaCache> caches = entry.getValue();
                if (caches.size() > 1) {
                    duplicateGroups++;
                    totalDuplicates += caches.size() - 1; // 减去要保留的一个
                }
            }
            
            System.out.println("总缓存数量: " + totalCaches);
            System.out.println("重复问题组数: " + duplicateGroups);
            System.out.println("重复记录总数: " + totalDuplicates);
            
            if (duplicateGroups > 0) {
                // 执行清理操作
                cacheService.cleanupDuplicateCaches();
                
                // 验证清理结果
                List<QaCache> remainingCaches = qaCacheRepository.findAll();
                int remainingCount = remainingCaches.size();
                int actualDeleted = totalCaches - remainingCount;
                
                System.out.println("清理完成，共删除 " + actualDeleted + " 条重复缓存记录");
                System.out.println("剩余缓存数量: " + remainingCount);
                System.out.println("=== 手动清理重复缓存完成 ===");
                
                Map<String, Object> data = new HashMap<>();
                data.put("totalCaches", totalCaches);
                data.put("duplicateGroups", duplicateGroups);
                data.put("totalDuplicates", totalDuplicates);
                data.put("deletedCount", actualDeleted);
                data.put("remainingCount", remainingCount);
                data.put("message", "已清理重复缓存，共删除 " + actualDeleted + " 条记录");
                
                return ApiResponse.success("重复缓存清理成功", data);
            } else {
                System.out.println("没有发现重复的缓存记录");
                System.out.println("=== 手动清理重复缓存完成 ===");
                
                Map<String, Object> data = new HashMap<>();
                data.put("totalCaches", totalCaches);
                data.put("duplicateGroups", 0);
                data.put("totalDuplicates", 0);
                data.put("deletedCount", 0);
                data.put("remainingCount", totalCaches);
                data.put("message", "没有发现重复的缓存记录");
                
                return ApiResponse.success("没有发现重复的缓存记录", data);
            }
        } catch (Exception e) {
            System.err.println("清理重复缓存时发生错误: " + e.getMessage());
            e.printStackTrace();
            return ApiResponse.fail("清理重复缓存时发生错误: " + e.getMessage());
        }
    }

    @GetMapping("/history")
    public ApiResponse getHistory(@RequestParam Integer userId, @RequestParam(required = false) Integer targetUserId) {
        try {
            boolean isAdmin = userId != null && userRepository.findById(userId).map(u -> Boolean.TRUE.equals(u.getIsAdmin())).orElse(false);
            List<Map<String, Object>> historyData = new ArrayList<>();
            if (isAdmin && targetUserId == null) {
                // 管理员查所有用户
                List<Integer> allUserIds = userRepository.findAll().stream().map(u -> u.getId()).collect(java.util.stream.Collectors.toList());
                for (Integer uid : allUserIds) {
                    List<String> sessionIds = qaHistoryRepository.findSessionIdsByUserId(uid);
                    for (String sessionId : sessionIds) {
                        try {
                            List<QaHistory> sessionHistory = qaHistoryRepository.findByUserIdAndSessionIdOrderByAskTimeAsc(uid, sessionId);
                            String title = generateSessionTitle(sessionHistory);
                            java.time.LocalDateTime lastMessageTime = sessionHistory.stream()
                                .map(QaHistory::getAskTime)
                                .max(java.time.LocalDateTime::compareTo)
                                .orElse(java.time.LocalDateTime.now());
                            List<Map<String, Object>> qaListWithUser = sessionHistory.stream().map(qa -> {
                                Map<String, Object> qaMap = new HashMap<>();
                                qaMap.put("question", qa.getQuestion());
                                qaMap.put("answer", qa.getAnswer());
                                qaMap.put("askTime", qa.getAskTime());
                                qaMap.put("userId", qa.getUserId());
                                userRepository.findById(qa.getUserId()).ifPresent(user -> {
                                    qaMap.put("username", user.getUsername());
                                });
                                return qaMap;
                            }).collect(java.util.stream.Collectors.toList());
                            Map<String, Object> sessionData = new HashMap<>();
                            sessionData.put("sessionId", sessionId);
                            sessionData.put("title", title);
                            sessionData.put("lastMessageTime", lastMessageTime);
                            sessionData.put("qaList", qaListWithUser);
                            sessionData.put("userId", uid);
                            historyData.add(sessionData);
                        } catch (Exception e) {
                            System.err.println("处理会话历史 " + sessionId + " 时发生错误: " + e.getMessage());
                        }
                    }
                }
            } else {
                final Integer queryUserId = (isAdmin && targetUserId != null) ? targetUserId : userId;
                List<String> sessionIds = qaHistoryRepository.findSessionIdsByUserId(queryUserId);
                historyData = sessionIds.stream()
                    .map(sessionId -> {
                        try {
                            List<QaHistory> sessionHistory = qaHistoryRepository.findByUserIdAndSessionIdOrderByAskTimeAsc(queryUserId, sessionId);
                            String title = generateSessionTitle(sessionHistory);
                            java.time.LocalDateTime lastMessageTime = sessionHistory.stream()
                                .map(QaHistory::getAskTime)
                                .max(java.time.LocalDateTime::compareTo)
                                .orElse(java.time.LocalDateTime.now());
                            List<Map<String, Object>> qaListWithUser = sessionHistory.stream().map(qa -> {
                                Map<String, Object> qaMap = new HashMap<>();
                                qaMap.put("question", qa.getQuestion());
                                qaMap.put("answer", qa.getAnswer());
                                qaMap.put("askTime", qa.getAskTime());
                                qaMap.put("userId", qa.getUserId());
                                userRepository.findById(qa.getUserId()).ifPresent(user -> {
                                    qaMap.put("username", user.getUsername());
                                });
                                return qaMap;
                            }).collect(java.util.stream.Collectors.toList());
                            Map<String, Object> sessionData = new HashMap<>();
                            sessionData.put("sessionId", sessionId);
                            sessionData.put("title", title);
                            sessionData.put("lastMessageTime", lastMessageTime);
                            sessionData.put("qaList", qaListWithUser);
                            sessionData.put("userId", queryUserId);
                            return sessionData;
                        } catch (Exception e) {
                            System.err.println("处理会话历史 " + sessionId + " 时发生错误: " + e.getMessage());
                            return null;
                        }
                    })
                    .filter(sessionData -> sessionData != null)
                    .collect(java.util.stream.Collectors.toList());
            }
            Map<String, Object> data = new HashMap<>();
            data.put("history", historyData);
            return ApiResponse.success("历史记录获取成功", data);
        } catch (Exception e) {
            System.err.println("获取历史记录时发生错误: " + e.getMessage());
            e.printStackTrace();
            return ApiResponse.fail("获取历史记录时发生错误: " + e.getMessage());
        }
    }

    @GetMapping("/cache-status")
    public ApiResponse getCacheStatus(@RequestParam(required = false) String sessionId) {
        try {
            System.out.println("=== 获取缓存状态 ===");
            
            List<QaCache> allCaches = qaCacheRepository.findAll();
            System.out.println("总缓存数量: " + allCaches.size());
            
            Map<String, Object> data = new HashMap<>();
            data.put("totalCaches", allCaches.size());
            
            if (sessionId != null && !sessionId.trim().isEmpty()) {
                List<QaCache> sessionCaches = cacheService.findBySessionId(sessionId);
                System.out.println("会话 " + sessionId + " 的缓存数量: " + sessionCaches.size());
                data.put("sessionId", sessionId);
                data.put("sessionCacheCount", sessionCaches.size());
                // 使用Stream API构建缓存详情
                List<Map<String, Object>> cacheDetails = sessionCaches.stream()
                    .map(cache -> {
                        Map<String, Object> detail = new HashMap<>();
                        detail.put("id", cache.getId());
                        detail.put("question", cache.getQuestion());
                        detail.put("answer", cache.getAnswer()); // 不再截断
                        detail.put("accessCount", cache.getAccessCount());
                        detail.put("createTime", cache.getCreateTime());
                        return detail;
                    })
                    .collect(java.util.stream.Collectors.toList());
                data.put("sessionCacheDetails", cacheDetails);
            }
            
            // 按会话ID分组统计 - 使用Stream API
            Map<String, Long> sessionStats = allCaches.stream()
                .filter(cache -> cache.getSessionId() != null)
                .collect(Collectors.groupingBy(
                    QaCache::getSessionId, 
                    Collectors.counting()
                ));
            
            data.put("sessionStats", sessionStats);
            System.out.println("会话统计: " + sessionStats);
            
            System.out.println("=== 缓存状态获取完成 ===");
            return ApiResponse.success("缓存状态获取成功", data);
        } catch (Exception e) {
            System.err.println("获取缓存状态时发生错误: " + e.getMessage());
            e.printStackTrace();
            return ApiResponse.fail("获取缓存状态时发生错误: " + e.getMessage());
        }
    }

    @PostMapping("/test-cache-save")
    public ApiResponse testCacheSave(@RequestParam String question, @RequestParam String answer, @RequestParam(required = false) String sessionId) {
        try {
            System.out.println("=== 测试缓存保存 ===");
            System.out.println("问题: " + question);
            System.out.println("答案: " + answer.substring(0, Math.min(50, answer.length())) + "...");
            System.out.println("会话ID: " + sessionId);
            
            QaCache savedCache = Optional.ofNullable(sessionId)
                .filter(id -> !id.trim().isEmpty())
                .map(id -> cacheService.saveSessionCache(question, answer, id))
                .orElseGet(() -> cacheService.saveCache(question, answer));
            
            System.out.println("保存缓存结果: " + (savedCache != null ? "成功" : "失败"));
            
            // 检查保存后的缓存状态
            List<QaCache> allCaches = qaCacheRepository.findByQuestion(question);
            System.out.println("相同问题的缓存数量: " + allCaches.size());
            
            Map<String, Object> data = new HashMap<>();
            data.put("savedCache", savedCache != null ? savedCache.getId() : null);
            data.put("cacheCount", allCaches.size());
            data.put("success", savedCache != null);
            
            return ApiResponse.success("缓存保存测试完成", data);
        } catch (Exception e) {
            System.err.println("测试缓存保存时发生错误: " + e.getMessage());
            e.printStackTrace();
            return ApiResponse.fail("测试缓存保存时发生错误: " + e.getMessage());
        }
    }

    // 仅保留缓存和历史相关私有方法（如有）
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

    /**
     * 从数据库构建上下文字符串 - 使用Stream API优化
     */
    private String buildContextFromDatabase(Integer userId, String sessionId, String currentQuestion) {
        try {
            // 获取当前会话的最近5条历史记录
            List<QaHistory> sessionHistory = qaHistoryRepository.findByUserIdAndSessionIdOrderByAskTimeAsc(userId, sessionId);
            int fromIndex = Math.max(0, sessionHistory.size() - 5);
            List<QaHistory> recentHistory = sessionHistory.subList(fromIndex, sessionHistory.size());
            StringBuilder context = new StringBuilder();
            context.append("sessionId: ").append(sessionId).append("\n");
            String historyContext = recentHistory.stream()
                .filter(qa -> qa.getQuestion() != null)
                .map(qa -> String.format("用户: %s\nAI: %s\n\n", qa.getQuestion(), qa.getAnswer()))
                .collect(java.util.stream.Collectors.joining());
            context.append(historyContext);
            context.append("用户: ").append(currentQuestion).append("\n");
            context.append("AI: ");
            return context.toString();
        } catch (Exception e) {
            return "sessionId: " + sessionId + "\n用户: " + currentQuestion + "\nAI: ";
        }
    }
}