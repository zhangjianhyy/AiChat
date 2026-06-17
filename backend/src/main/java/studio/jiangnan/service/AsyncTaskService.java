package studio.jiangnan.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import studio.jiangnan.domain.QaCache;
import studio.jiangnan.domain.QaHistory;
import studio.jiangnan.repository.QaCacheRepository;
import studio.jiangnan.repository.QaHistoryRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;

@Service
public class AsyncTaskService {

    @Autowired
    private QaCacheRepository qaCacheRepository;

    @Autowired
    private QaHistoryRepository qaHistoryRepository;

    /**
     * 异步AI响应处理 - 使用AI线程池
     */
    @Async("aiTaskExecutor")
    public CompletableFuture<String> processAIResponseAsync(String question, String context) {
        try {
            // 模拟AI处理时间
            Thread.sleep(1000);
            String response = "这是异步处理的AI响应: " + question;
            System.out.println("AI线程池处理完成: " + Thread.currentThread().getName());
            return CompletableFuture.completedFuture(response);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            CompletableFuture<String> future = new CompletableFuture<>();
            future.completeExceptionally(e);
            return future;
        }
    }

    /**
     * 异步缓存清理 - 使用缓存清理线程池
     */
    @Async("cacheCleanupExecutor")
    public CompletableFuture<Integer> cleanupCacheAsync() {
        try {
            System.out.println("开始异步缓存清理: " + Thread.currentThread().getName());
            
            // 清理过期缓存
            LocalDateTime expireTime = LocalDateTime.now().minusHours(12);
            List<QaCache> expiredCaches = qaCacheRepository.findExpiredCache(expireTime);
            
            if (!expiredCaches.isEmpty()) {
                qaCacheRepository.deleteAll(expiredCaches);
                System.out.println("异步缓存清理完成，删除了 " + expiredCaches.size() + " 条记录");
            }
            
            return CompletableFuture.completedFuture(expiredCaches.size());
        } catch (Exception e) {
            System.err.println("异步缓存清理失败: " + e.getMessage());
            CompletableFuture<Integer> future = new CompletableFuture<>();
            future.completeExceptionally(e);
            return future;
        }
    }

    /**
     * 异步批量数据库操作 - 使用数据库线程池
     */
    @Async("dbTaskExecutor")
    public CompletableFuture<Integer> batchProcessHistoryAsync(List<QaHistory> historyList) {
        try {
            System.out.println("开始异步批量处理历史记录: " + Thread.currentThread().getName());
            
            int processedCount = 0;
            for (QaHistory history : historyList) {
                // 模拟批量处理
                qaHistoryRepository.save(history);
                processedCount++;
                
                if (processedCount % 100 == 0) {
                    System.out.println("已处理 " + processedCount + " 条记录");
                }
            }
            
            System.out.println("异步批量处理完成，共处理 " + processedCount + " 条记录");
            return CompletableFuture.completedFuture(processedCount);
        } catch (Exception e) {
            System.err.println("异步批量处理失败: " + e.getMessage());
            CompletableFuture<Integer> future = new CompletableFuture<>();
            future.completeExceptionally(e);
            return future;
        }
    }

    /**
     * 异步通用任务 - 使用通用异步线程池
     */
    @Async("asyncTaskExecutor")
    public CompletableFuture<String> executeAsyncTask(String taskName) {
        try {
            System.out.println("开始执行异步任务: " + taskName + " - " + Thread.currentThread().getName());
            
            // 模拟任务执行时间
            Thread.sleep(2000);
            
            String result = "任务 " + taskName + " 执行完成";
            System.out.println("异步任务执行完成: " + result);
            
            return CompletableFuture.completedFuture(result);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            CompletableFuture<String> future = new CompletableFuture<>();
            future.completeExceptionally(e);
            return future;
        }
    }

    /**
     * 异步缓存统计 - 使用通用异步线程池
     */
    @Async("asyncTaskExecutor")
    public CompletableFuture<CacheStats> getCacheStatsAsync() {
        try {
            System.out.println("开始异步获取缓存统计: " + Thread.currentThread().getName());
            
            long totalCount = qaCacheRepository.getCacheCount();
            long activeCount = qaCacheRepository.count();
            
            CacheStats stats = new CacheStats(totalCount, activeCount, 0);
            System.out.println("异步缓存统计完成: " + stats);
            
            return CompletableFuture.completedFuture(stats);
        } catch (Exception e) {
            System.err.println("异步缓存统计失败: " + e.getMessage());
            CompletableFuture<CacheStats> future = new CompletableFuture<>();
            future.completeExceptionally(e);
            return future;
        }
    }

    /**
     * 异步导入知识库到缓存 - 使用数据库线程池
     */
    @Async("dbTaskExecutor")
    public CompletableFuture<Integer> importKnowledgeToCacheAsync() {
        try {
            System.out.println("开始异步导入知识库到缓存: " + Thread.currentThread().getName());
            
            // 这里可以添加从知识库导入到缓存的逻辑
            int importedCount = 0;
            
            System.out.println("异步导入知识库完成，共导入 " + importedCount + " 条记录");
            return CompletableFuture.completedFuture(importedCount);
        } catch (Exception e) {
            System.err.println("异步导入知识库失败: " + e.getMessage());
            CompletableFuture<Integer> future = new CompletableFuture<>();
            future.completeExceptionally(e);
            return future;
        }
    }

    /**
     * 异步保存QaHistory - 使用通用异步线程池
     */
    @Async("asyncTaskExecutor")
    public CompletableFuture<Void> saveQaHistoryAsync(QaHistory qaHistory) {
        try {
            qaHistoryRepository.save(qaHistory);
            return CompletableFuture.completedFuture(null);
        } catch (Exception e) {
            System.err.println("异步保存QaHistory失败: " + e.getMessage());
            CompletableFuture<Void> future = new CompletableFuture<>();
            future.completeExceptionally(e);
            return future;
        }
    }

    /**
     * 缓存统计信息内部类
     */
    public static class CacheStats {
        private final long totalCount;
        private final long activeCount;
        private final long hitCount;

        public CacheStats(long totalCount, long activeCount, long hitCount) {
            this.totalCount = totalCount;
            this.activeCount = activeCount;
            this.hitCount = hitCount;
        }

        public long getTotalCount() { return totalCount; }
        public long getActiveCount() { return activeCount; }
        public long getHitCount() { return hitCount; }

        @Override
        public String toString() {
            return String.format("CacheStats{total=%d, active=%d, hits=%d}", totalCount, activeCount, hitCount);
        }
    }
} 