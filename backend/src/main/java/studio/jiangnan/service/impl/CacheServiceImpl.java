package studio.jiangnan.service.impl;

import java.util.List;

import lombok.var;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import studio.jiangnan.domain.QaCache;
import studio.jiangnan.domain.Knowledge;
import studio.jiangnan.domain.QaHistory;
import studio.jiangnan.repository.QaCacheRepository;
import studio.jiangnan.repository.KnowledgeRepository;
import studio.jiangnan.service.CacheService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.function.Predicate;
import org.apache.commons.text.similarity.LevenshteinDistance;

@Service
public class CacheServiceImpl implements CacheService {
    
    @Autowired
    private QaCacheRepository qaCacheRepository;
    
    @Autowired
    private KnowledgeRepository knowledgeRepository;
    
    // 缓存配置
    @Value("${cache.max.size:1000}")
    private int maxCacheSize;
    
    @Value("${cache.expire.hours:24}")
    private int cacheExpireHours;
    
    @Value("${cache.cleanup.ratio:0.2}")
    private double cleanupRatio;
    
    // LFU清理阈值 - 当缓存达到80%时开始清理
    @Value("${cache.lfu.threshold:0.8}")
    private double lfuThreshold;
    
    // 缓存统计
    private final AtomicLong hitCount = new AtomicLong(0);
    private final AtomicLong missCount = new AtomicLong(0);
    
    @Override
    public List<QaCache> findByQuestion(String question) {
        List<QaCache> caches = qaCacheRepository.findByQuestion(question);
        
        // 使用Stream API进行日志记录
        if (caches.size() > 1) {
            System.out.println("发现多个相同问题的缓存记录，数量: " + caches.size());
            System.out.println("问题: " + question);
            caches.stream()
                .map(cache -> String.format("  - 缓存ID: %d, 会话ID: %s, 访问次数: %d, 创建时间: %s", 
                    cache.getId(), cache.getSessionId(), cache.getAccessCount(), cache.getCreateTime()))
                .forEach(System.out::println);
        }
        
        // 跳过question为null的缓存
        caches.removeIf(cache -> cache.getQuestion() == null);
        
        return caches;
    }
    
    @Override
    public QaCache saveCache(String question, String answer) {
        // 检查缓存大小，如果超过限制则执行LFU清理
        long currentSize = qaCacheRepository.getCacheCount();
        if (currentSize >= maxCacheSize) {
            performLFUCleanup();
        }
        
        // 使用Stream API检查是否已存在相同问题的全局缓存
        boolean hasGlobalCache = qaCacheRepository.findByQuestion(question).stream()
            .anyMatch(cache -> cache.getSessionId() == null || cache.getSessionId().trim().isEmpty());
        
        if (hasGlobalCache) {
            System.out.println("发现重复的全局缓存，跳过保存 - 问题: " + question.substring(0, Math.min(30, question.length())) + "...");
            return qaCacheRepository.findByQuestion(question).stream()
                .filter(cache -> cache.getSessionId() == null || cache.getSessionId().trim().isEmpty())
                .findFirst()
                .orElse(null);
        }
        
        // 创建新的缓存记录
        QaCache cache = new QaCache(question, answer);
        return qaCacheRepository.save(cache);
    }
    
    @Override
    public void incrementAccessCount(QaCache cache) {
        cache.incrementAccessCount();
        qaCacheRepository.save(cache);
    }
    
    @Override
    public void performLFUCleanup() {
        long currentSize = qaCacheRepository.getCacheCount();
        long threshold = (long) (maxCacheSize * lfuThreshold);
        
        System.out.println("=== LFU缓存清理检查 ===");
        System.out.println("当前缓存大小: " + currentSize + "/" + maxCacheSize);
        System.out.println("清理阈值: " + threshold);
        
        if (currentSize <= threshold) {
            System.out.println("缓存大小未超过阈值，跳过清理");
            return;
        }
        
        // 计算需要删除的数量 - 删除20%的缓存
        int deleteCount = (int) (currentSize * cleanupRatio);
        if (deleteCount <= 0) {
            deleteCount = 1;
        }
        
        System.out.println("需要删除的缓存数量: " + deleteCount);
        
        // 获取访问次数最少的记录
        List<QaCache> leastUsedCaches = qaCacheRepository.findLeastFrequentlyUsedForDeletion();
        int deleteSize = Math.min(deleteCount, leastUsedCaches.size());
        
        // 使用Stream API进行删除操作
        leastUsedCaches.stream()
            .limit(deleteSize)
            .forEach(cache -> {
                qaCacheRepository.delete(cache);
                System.out.println("删除缓存: " + cache.getQuestion().substring(0, Math.min(30, cache.getQuestion().length())) + "...");
            });
        
        System.out.println("LFU缓存清理完成，删除了 " + deleteSize + " 条记录");
        System.out.println("清理后缓存大小: " + (currentSize - deleteSize));
        System.out.println("=== LFU缓存清理完成 ===");
    }
    
    @Override
    public void performTimeExpirationCleanup() {
        LocalDateTime expireTime = LocalDateTime.now().minusHours(cacheExpireHours);
        List<QaCache> expiredCaches = qaCacheRepository.findExpiredCache(expireTime);
        
        if (!expiredCaches.isEmpty()) {
            qaCacheRepository.deleteAll(expiredCaches);
            System.out.println("时间过期清理完成，删除了 " + expiredCaches.size() + " 条记录");
        }
    }
    
    @Override
    public CacheStats getCacheStats() {
        long totalCount = qaCacheRepository.getCacheCount();
        long hits = hitCount.get();
        long misses = missCount.get();
        return new CacheStats(totalCount, hits, misses);
    }
    
    @Override
    public void clearAllCache() {
        qaCacheRepository.deleteAll();
        System.out.println("所有缓存已清空");
    }
    
    @Override
    public void importFromKnowledge() {
        List<Knowledge> knowledgeList = knowledgeRepository.findAllActive();
        
        // 使用Stream API进行导入操作
        long importedCount = knowledgeList.stream()
            .filter(knowledge -> !existsByQuestion(knowledge.getQuestion()))
            .mapToLong(knowledge -> {
                try {
                    QaCache cache = new QaCache(knowledge.getQuestion(), knowledge.getAnswer());
                    qaCacheRepository.save(cache);
                    return 1L;
                } catch (Exception e) {
                    System.err.println("导入知识库条目失败: " + e.getMessage());
                    return 0L;
                }
            })
            .sum();
        
        System.out.println("从知识库导入缓存完成，共导入 " + importedCount + " 条记录");
    }
    
    @Override
    public boolean existsByQuestion(String question) {
        List<QaCache> caches = qaCacheRepository.findByQuestion(question);
        return !caches.isEmpty();
    }
    
    @Override
    public QaCache saveSessionCache(String question, String answer, String sessionId) {
        // 使用Optional进行参数验证
        return Optional.ofNullable(sessionId)
            .filter(id -> !id.trim().isEmpty())
            .filter(id -> question != null && !question.trim().isEmpty() && answer != null && !answer.trim().isEmpty())
            .map(id -> {
                // 检查是否已存在相同问题的会话缓存
                return qaCacheRepository.findByQuestion(question).stream()
                    .filter(cache -> id.equals(cache.getSessionId()))
                    .findFirst()
                    .orElseGet(() -> {
                        System.out.println("保存会话缓存 - 会话ID: " + id + ", 问题: " + question.substring(0, Math.min(30, question.length())) + "...");
                        QaCache cache = new QaCache(question, answer, id);
                        return qaCacheRepository.save(cache);
                    });
            })
            .orElseGet(() -> {
                System.err.println("警告: 尝试保存无效的会话缓存，跳过保存");
                System.err.println("会话ID: " + sessionId + ", 问题: " + question);
                return null;
            });
    }
    
    @Override
    public List<QaCache> findBySessionId(String sessionId) {
        List<QaCache> caches = qaCacheRepository.findBySessionId(sessionId);
        // 跳过question为null的缓存
        caches.removeIf(cache -> cache.getQuestion() == null);
        return caches;
    }
    
    @Override
    @Transactional
    public void deleteBySessionId(String sessionId) {
        try {
            System.out.println("=== CacheServiceImpl.deleteBySessionId ===");
            System.out.println("开始删除会话缓存: " + sessionId);
            
            // 先查询要删除的缓存数量
            List<QaCache> cachesToDelete = qaCacheRepository.findBySessionId(sessionId);
            System.out.println("查询到要删除的缓存数量: " + cachesToDelete.size());
            
            // 使用批量删除操作，更高效
            int deletedCount = qaCacheRepository.deleteBySessionId(sessionId);
            System.out.println("数据库删除操作返回的删除数量: " + deletedCount);
            
            // 验证删除结果
            List<QaCache> remainingCaches = qaCacheRepository.findBySessionId(sessionId);
            System.out.println("删除后查询到的剩余缓存数量: " + remainingCaches.size());
            
            if (remainingCaches.size() > 0) {
                System.err.println("警告: 删除后仍有缓存残留!");
                remainingCaches.stream()
                    .map(cache -> String.format("  - 残留缓存ID: %d, 问题: %s", cache.getId(), cache.getQuestion()))
                    .forEach(System.err::println);
            }
            
            System.out.println("会话 " + sessionId + " 缓存删除完成，共删除 " + deletedCount + " 条记录");
            System.out.println("=== CacheServiceImpl.deleteBySessionId 完成 ===");
        } catch (Exception e) {
            System.err.println("删除会话缓存失败: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("删除会话缓存失败: " + e.getMessage(), e);
        }
    }
    
    @Override
    @Transactional
    public void deleteBySessionIdNot(String sessionId) {
        int deletedCount = qaCacheRepository.deleteBySessionIdNot(sessionId);
        System.out.println("删除其他会话缓存完成，共删除 " + deletedCount + " 条记录");
    }
    
    @Override
    @Transactional
    public void deleteEmptySessionIdCaches() {
        int deletedCount = qaCacheRepository.deleteEmptySessionIdCaches();
        System.out.println("删除空会话ID缓存完成，共删除 " + deletedCount + " 条记录");
    }
    
    @Override
    @Transactional
    public void cleanupDuplicateCaches() {
        // 使用Stream API进行重复缓存清理
        qaCacheRepository.findAll().stream()
            .collect(Collectors.groupingBy(QaCache::getQuestion))
            .values().stream()
            .filter(caches -> caches.size() > 1)
            .forEach(caches -> {
                // 保留访问次数最多的缓存
                QaCache bestCache = caches.stream()
                    .max((a, b) -> Integer.compare(a.getAccessCount(), b.getAccessCount()))
                    .orElse(caches.get(0));
                
                // 删除其他重复的缓存
                caches.stream()
                    .filter(cache -> !cache.getId().equals(bestCache.getId()))
                    .forEach(qaCacheRepository::delete);
                
                System.out.println("清理重复缓存: " + bestCache.getQuestion().substring(0, Math.min(30, bestCache.getQuestion().length())) + 
                    "..., 保留缓存ID: " + bestCache.getId() + ", 删除 " + (caches.size() - 1) + " 条重复记录");
            });
    }
    
    @Override
    public void importSessionHistory(String sessionId, List<QaHistory> historyList) {
        // 先删除该会话的旧缓存
        deleteBySessionId(sessionId);
        
        // 使用Stream API进行导入操作
        long importedCount = historyList.stream()
            .mapToLong(history -> {
                try {
                    QaCache cache = new QaCache(history.getQuestion(), history.getAnswer(), sessionId);
                    qaCacheRepository.save(cache);
                    return 1L;
                } catch (Exception e) {
                    System.err.println("导入会话历史失败: " + e.getMessage());
                    return 0L;
                }
            })
            .sum();
        
        System.out.println("会话 " + sessionId + " 历史记录导入缓存完成，共导入 " + importedCount + " 条记录");
    }
    
    /**
     * 定时执行LFU清理（每30分钟执行一次）
     */
    @Scheduled(fixedRate = 1800000) // 30分钟
    public void scheduledLFUCleanup() {
        System.out.println("=== 执行定时LFU缓存清理 ===");
        performLFUCleanup();
    }
    
    /**
     * 定时执行时间过期清理（每2小时执行一次）
     */
    @Scheduled(fixedRate = 7200000) // 2小时
    public void scheduledTimeExpirationCleanup() {
        System.out.println("=== 执行定时过期缓存清理 ===");
        performTimeExpirationCleanup();
    }
    
    /**
     * 定时执行空会话ID缓存清理（每小时执行一次）
     */
    @Scheduled(fixedRate = 3600000) // 1小时
    public void scheduledEmptySessionIdCleanup() {
        System.out.println("=== 执行定时空会话ID缓存清理 ===");
        deleteEmptySessionIdCaches();
    }
    
    /**
     * 定时执行重复缓存清理（每4小时执行一次）
     */
    @Scheduled(fixedRate = 14400000) // 4小时
    public void scheduledDuplicateCacheCleanup() {
        System.out.println("=== 执行定时重复缓存清理 ===");
        cleanupDuplicateCaches();
    }
    
    /**
     * 获取缓存配置信息
     */
    public String getCacheConfigInfo() {
        return String.format(
            "缓存配置 - 最大大小: %d, 过期时间: %d小时, 清理比例: %.2f",
            maxCacheSize, cacheExpireHours, cleanupRatio
        );
    }

    /**
     * 会话缓存模糊查找：先精确，再Levenshtein距离<=2
     */
    public Optional<QaCache> findSessionCacheFuzzy(String question, String sessionId) {
        if (question == null) return Optional.empty();
        List<QaCache> caches = findBySessionId(sessionId);
        // 1. 精确匹配
        Optional<QaCache> exact = caches.stream()
            .filter(cache -> question.equals(cache.getQuestion()))
            .findFirst();
        if (exact.isPresent()) return exact;
        // 2. Levenshtein距离<=2的模糊匹配，跳过null
        LevenshteinDistance ld = LevenshteinDistance.getDefaultInstance();
        return caches.stream()
            .filter(cache -> cache.getQuestion() != null)
            .filter(cache -> ld.apply(cache.getQuestion(), question) <= 2)
            .findFirst();
    }
} 