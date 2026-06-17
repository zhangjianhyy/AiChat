package studio.jiangnan.service;

import studio.jiangnan.domain.QaCache;
import studio.jiangnan.domain.QaHistory;

import java.util.List;
import java.util.Optional;

public interface CacheService {
    
    /**
     * 根据问题查找缓存
     */
    List<QaCache> findByQuestion(String question);
    
    /**
     * 保存或更新缓存
     */
    QaCache saveCache(String question, String answer);
    
    /**
     * 增加缓存访问次数
     */
    void incrementAccessCount(QaCache cache);
    
    /**
     * 执行LFU缓存清理
     */
    void performLFUCleanup();
    
    /**
     * 执行时间过期清理
     */
    void performTimeExpirationCleanup();
    
    /**
     * 清空所有缓存
     */
    void clearAllCache();
    
    /**
     * 获取缓存统计信息
     */
    CacheStats getCacheStats();
    
    /**
     * 从知识库导入问题到缓存
     */
    void importFromKnowledge();
    
    /**
     * 检查问题是否已存在于缓存中
     */
    boolean existsByQuestion(String question);
    
    /**
     * 保存会话缓存
     */
    QaCache saveSessionCache(String question, String answer, String sessionId);
    
    /**
     * 根据会话ID查找缓存
     */
    List<QaCache> findBySessionId(String sessionId);
    
    /**
     * 根据会话ID删除缓存
     */
    void deleteBySessionId(String sessionId);
    
    /**
     * 删除与指定会话ID不符的缓存
     */
    void deleteBySessionIdNot(String sessionId);
    
    /**
     * 删除空会话ID的缓存
     */
    void deleteEmptySessionIdCaches();
    
    /**
     * 清理重复的缓存记录（保留访问次数最多的）
     */
    void cleanupDuplicateCaches();
    
    /**
     * 将会话历史导入缓存
     */
    void importSessionHistory(String sessionId, List<QaHistory> historyList);
    
    /**
     * 缓存统计信息
     */
    class CacheStats {
        private long totalCacheCount;
        private long hitCount;
        private long missCount;
        private double hitRate;
        
        public CacheStats(long totalCacheCount, long hitCount, long missCount) {
            this.totalCacheCount = totalCacheCount;
            this.hitCount = hitCount;
            this.missCount = missCount;
            this.hitRate = totalCacheCount > 0 ? (double) hitCount / totalCacheCount : 0.0;
        }
        
        // Getter方法
        public long getTotalCacheCount() { return totalCacheCount; }
        public long getHitCount() { return hitCount; }
        public long getMissCount() { return missCount; }
        public double getHitRate() { return hitRate; }
    }
} 