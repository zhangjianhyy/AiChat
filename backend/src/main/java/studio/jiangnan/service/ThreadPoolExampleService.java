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
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class ThreadPoolExampleService {

    @Autowired
    private QaCacheRepository qaCacheRepository;

    @Autowired
    private QaHistoryRepository qaHistoryRepository;

    private final AtomicInteger taskCounter = new AtomicInteger(0);

    /**
     * 示例1: 异步批量处理历史记录
     * 使用数据库线程池处理大量数据
     */
    @Async("dbTaskExecutor")
    public CompletableFuture<String> processHistoryBatchAsync(List<QaHistory> historyList) {
        int taskId = taskCounter.incrementAndGet();
        String threadName = Thread.currentThread().getName();
        
        System.out.println("任务 " + taskId + " 开始处理历史记录批次，线程: " + threadName);
        
        try {
            int processedCount = 0;
            for (QaHistory history : historyList) {
                // 模拟处理逻辑
                qaHistoryRepository.save(history);
                processedCount++;
                
                // 每处理100条记录输出一次进度
                if (processedCount % 100 == 0) {
                    System.out.println("任务 " + taskId + " 已处理 " + processedCount + " 条记录");
                }
            }
            
            String result = "任务 " + taskId + " 完成，共处理 " + processedCount + " 条记录";
            System.out.println(result + "，线程: " + threadName);
            return CompletableFuture.completedFuture(result);
            
        } catch (Exception e) {
            String errorMsg = "任务 " + taskId + " 处理失败: " + e.getMessage();
            System.err.println(errorMsg + "，线程: " + threadName);
            CompletableFuture<String> future = new CompletableFuture<>();
            future.completeExceptionally(e);
            return future;
        }
    }

    /**
     * 示例2: 异步缓存清理任务
     * 使用缓存清理线程池
     */
    @Async("cacheCleanupExecutor")
    public CompletableFuture<Integer> cleanupExpiredCacheAsync() {
        int taskId = taskCounter.incrementAndGet();
        String threadName = Thread.currentThread().getName();
        
        System.out.println("任务 " + taskId + " 开始清理过期缓存，线程: " + threadName);
        
        try {
            // 清理12小时前的缓存
            LocalDateTime expireTime = LocalDateTime.now().minusHours(12);
            List<QaCache> expiredCaches = qaCacheRepository.findExpiredCache(expireTime);
            
            int deletedCount = 0;
            if (!expiredCaches.isEmpty()) {
                qaCacheRepository.deleteAll(expiredCaches);
                deletedCount = expiredCaches.size();
            }
            
            String result = "任务 " + taskId + " 缓存清理完成，删除了 " + deletedCount + " 条过期记录";
            System.out.println(result + "，线程: " + threadName);
            return CompletableFuture.completedFuture(deletedCount);
            
        } catch (Exception e) {
            String errorMsg = "任务 " + taskId + " 缓存清理失败: " + e.getMessage();
            System.err.println(errorMsg + "，线程: " + threadName);
            CompletableFuture<Integer> future = new CompletableFuture<>();
            future.completeExceptionally(e);
            return future;
        }
    }

    /**
     * 示例3: 异步AI响应处理
     * 使用AI线程池处理AI请求
     */
    @Async("aiTaskExecutor")
    public CompletableFuture<String> processAIRequestAsync(String question, String context) {
        int taskId = taskCounter.incrementAndGet();
        String threadName = Thread.currentThread().getName();
        
        System.out.println("任务 " + taskId + " 开始处理AI请求，线程: " + threadName);
        System.out.println("问题: " + question);
        
        try {
            // 模拟AI处理时间
            Thread.sleep(1000 + (int)(Math.random() * 2000));
            
            // 模拟AI响应
            String response = "这是任务 " + taskId + " 的AI响应: " + question + " 的处理结果";
            
            String result = "任务 " + taskId + " AI处理完成，线程: " + threadName;
            System.out.println(result);
            return CompletableFuture.completedFuture(response);
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            String errorMsg = "任务 " + taskId + " AI处理被中断";
            System.err.println(errorMsg + "，线程: " + threadName);
            CompletableFuture<String> future = new CompletableFuture<>();
            future.completeExceptionally(e);
            return future;
        } catch (Exception e) {
            String errorMsg = "任务 " + taskId + " AI处理失败: " + e.getMessage();
            System.err.println(errorMsg + "，线程: " + threadName);
            CompletableFuture<String> future = new CompletableFuture<>();
            future.completeExceptionally(e);
            return future;
        }
    }

    /**
     * 示例4: 并发处理多个任务
     * 使用通用异步线程池
     */
    @Async("asyncTaskExecutor")
    public CompletableFuture<String> executeConcurrentTaskAsync(String taskName, int duration) {
        int taskId = taskCounter.incrementAndGet();
        String threadName = Thread.currentThread().getName();
        
        System.out.println("任务 " + taskId + " 开始执行并发任务: " + taskName + "，线程: " + threadName);
        
        try {
            // 模拟任务执行时间
            Thread.sleep(duration);
            
            String result = "任务 " + taskId + " 并发任务 " + taskName + " 执行完成，耗时: " + duration + "ms";
            System.out.println(result + "，线程: " + threadName);
            return CompletableFuture.completedFuture(result);
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            String errorMsg = "任务 " + taskId + " 并发任务被中断";
            System.err.println(errorMsg + "，线程: " + threadName);
            CompletableFuture<String> future = new CompletableFuture<>();
            future.completeExceptionally(e);
            return future;
        } catch (Exception e) {
            String errorMsg = "任务 " + taskId + " 并发任务失败: " + e.getMessage();
            System.err.println(errorMsg + "，线程: " + threadName);
            CompletableFuture<String> future = new CompletableFuture<>();
            future.completeExceptionally(e);
            return future;
        }
    }

    /**
     * 示例5: 异步统计任务
     * 使用通用异步线程池进行统计计算
     */
    @Async("asyncTaskExecutor")
    public CompletableFuture<StatisticsResult> calculateStatisticsAsync() {
        int taskId = taskCounter.incrementAndGet();
        String threadName = Thread.currentThread().getName();
        
        System.out.println("任务 " + taskId + " 开始计算统计信息，线程: " + threadName);
        
        try {
            // 模拟统计计算
            Thread.sleep(500);
            
            long totalCacheCount = qaCacheRepository.getCacheCount();
            long totalHistoryCount = qaHistoryRepository.count();
            
            StatisticsResult result = new StatisticsResult(
                taskId,
                totalCacheCount,
                totalHistoryCount,
                System.currentTimeMillis()
            );
            
            String resultMsg = "任务 " + taskId + " 统计计算完成，缓存: " + totalCacheCount + "，历史: " + totalHistoryCount;
            System.out.println(resultMsg + "，线程: " + threadName);
            return CompletableFuture.completedFuture(result);
            
        } catch (Exception e) {
            String errorMsg = "任务 " + taskId + " 统计计算失败: " + e.getMessage();
            System.err.println(errorMsg + "，线程: " + threadName);
            CompletableFuture<StatisticsResult> future = new CompletableFuture<>();
            future.completeExceptionally(e);
            return future;
        }
    }

    /**
     * 统计结果内部类
     */
    public static class StatisticsResult {
        private final int taskId;
        private final long cacheCount;
        private final long historyCount;
        private final long timestamp;

        public StatisticsResult(int taskId, long cacheCount, long historyCount, long timestamp) {
            this.taskId = taskId;
            this.cacheCount = cacheCount;
            this.historyCount = historyCount;
            this.timestamp = timestamp;
        }

        public int getTaskId() { return taskId; }
        public long getCacheCount() { return cacheCount; }
        public long getHistoryCount() { return historyCount; }
        public long getTimestamp() { return timestamp; }

        @Override
        public String toString() {
            return String.format("StatisticsResult{taskId=%d, cache=%d, history=%d, time=%d}", 
                taskId, cacheCount, historyCount, timestamp);
        }
    }
} 