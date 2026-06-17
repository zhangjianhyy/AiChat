package studio.jiangnan.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.bind.annotation.*;
import studio.jiangnan.response.ApiResponse;
import studio.jiangnan.service.AsyncTaskService;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@RestController
@RequestMapping("/api/thread-pool")
public class ThreadPoolController {

    @Autowired
    private AsyncTaskService asyncTaskService;

    @Autowired
    private ThreadPoolTaskExecutor aiTaskExecutor;

    @Autowired
    private ThreadPoolTaskExecutor cacheCleanupExecutor;

    @Autowired
    private ThreadPoolTaskExecutor dbTaskExecutor;

    @Autowired
    private ThreadPoolTaskExecutor asyncTaskExecutor;

    /**
     * 获取所有线程池状态
     */
    @GetMapping("/status")
    public ApiResponse getThreadPoolStatus() {
        try {
            Map<String, Object> status = new HashMap<>();
            
            // AI线程池状态
            Map<String, Object> aiStatus = getExecutorStatus(aiTaskExecutor);
            status.put("aiTaskExecutor", aiStatus);
            
            // 缓存清理线程池状态
            Map<String, Object> cacheStatus = getExecutorStatus(cacheCleanupExecutor);
            status.put("cacheCleanupExecutor", cacheStatus);
            
            // 数据库线程池状态
            Map<String, Object> dbStatus = getExecutorStatus(dbTaskExecutor);
            status.put("dbTaskExecutor", dbStatus);
            
            // 通用异步线程池状态
            Map<String, Object> asyncStatus = getExecutorStatus(asyncTaskExecutor);
            status.put("asyncTaskExecutor", asyncStatus);
            
            return ApiResponse.success("线程池状态获取成功", status);
        } catch (Exception e) {
            return ApiResponse.fail("获取线程池状态失败: " + e.getMessage());
        }
    }

    /**
     * 执行异步AI任务
     */
    @PostMapping("/ai-task")
    public ApiResponse executeAITask(@RequestBody Map<String, String> request) {
        try {
            String question = request.get("question");
            String context = request.get("context");
            
            if (question == null || question.trim().isEmpty()) {
                return ApiResponse.fail("问题不能为空");
            }
            
            CompletableFuture<String> future = asyncTaskService.processAIResponseAsync(question, context);

            Map<String, Object> data = new HashMap<>();
            data.put("taskId", System.currentTimeMillis());
            data.put("status", "submitted");
            return ApiResponse.success("AI异步任务已提交", data);
        } catch (Exception e) {
            return ApiResponse.fail("提交AI异步任务失败: " + e.getMessage());
        }
    }

    /**
     * 执行异步缓存清理
     */
    @PostMapping("/cache-cleanup")
    public ApiResponse executeCacheCleanup() {
        try {
            CompletableFuture<Integer> future = asyncTaskService.cleanupCacheAsync();

            Map<String, Object> data = new HashMap<>();
            data.put("taskId", System.currentTimeMillis());
            data.put("status", "submitted");
            return ApiResponse.success("缓存清理异步任务已提交", data);
        } catch (Exception e) {
            return ApiResponse.fail("提交缓存清理任务失败: " + e.getMessage());
        }
    }

    /**
     * 执行异步通用任务
     */
    @PostMapping("/async-task")
    public ApiResponse executeAsyncTask(@RequestBody Map<String, String> request) {
        try {
            String taskName = request.get("taskName");
            
            if (taskName == null || taskName.trim().isEmpty()) {
                taskName = "默认任务";
            }
            
            CompletableFuture<String> future = asyncTaskService.executeAsyncTask(taskName);

            Map<String, Object> data = new HashMap<>();
            data.put("taskId", System.currentTimeMillis());
            data.put("taskName", taskName);
            data.put("status", "submitted");
            return ApiResponse.success("异步任务已提交", data);
        } catch (Exception e) {
            return ApiResponse.fail("提交异步任务失败: " + e.getMessage());
        }
    }

    /**
     * 获取异步缓存统计
     */
    @GetMapping("/cache-stats")
    public ApiResponse getCacheStatsAsync() {
        try {
            CompletableFuture<AsyncTaskService.CacheStats> future = asyncTaskService.getCacheStatsAsync();

            Map<String, Object> data = new HashMap<>();
            data.put("taskId", System.currentTimeMillis());
            data.put("status", "submitted");
            return ApiResponse.success("缓存统计异步任务已提交", data);
        } catch (Exception e) {
            return ApiResponse.fail("提交缓存统计任务失败: " + e.getMessage());
        }
    }

    /**
     * 测试多个异步任务并发执行
     */
    @PostMapping("/concurrent-tasks")
    public ApiResponse executeConcurrentTasks(@RequestBody Map<String, Object> request) {
        try {
            int taskCount = (Integer) request.getOrDefault("taskCount", 5);
            
            CompletableFuture<String>[] futures = new CompletableFuture[taskCount];
            
            for (int i = 0; i < taskCount; i++) {
                futures[i] = asyncTaskService.executeAsyncTask("并发任务-" + (i + 1));
            }

            Map<String, Object> data = new HashMap<>();
            data.put("taskId", System.currentTimeMillis());
            data.put("taskCount", taskCount);
            data.put("status", "submitted");
            return ApiResponse.success("并发异步任务已提交", data);
        } catch (Exception e) {
            return ApiResponse.fail("提交并发任务失败: " + e.getMessage());
        }
    }

    /**
     * 获取线程池详细信息
     */
    @GetMapping("/{executorName}/details")
    public ApiResponse getExecutorDetails(@PathVariable String executorName) {
        try {
            ThreadPoolTaskExecutor executor = getExecutorByName(executorName);
            if (executor == null) {
                return ApiResponse.fail("未找到指定的线程池: " + executorName);
            }
            
            Map<String, Object> details = getExecutorStatus(executor);
            details.put("executorName", executorName);
            details.put("threadNamePrefix", executor.getThreadNamePrefix());
            details.put("rejectedExecutionHandler", executor.getThreadPoolExecutor().getRejectedExecutionHandler().getClass().getSimpleName());
            
            return ApiResponse.success("线程池详细信息获取成功", details);
        } catch (Exception e) {
            return ApiResponse.fail("获取线程池详细信息失败: " + e.getMessage());
        }
    }

    /**
     * 获取执行器状态信息
     */
    private Map<String, Object> getExecutorStatus(ThreadPoolTaskExecutor executor) {
        Map<String, Object> status = new HashMap<>();
        
        status.put("corePoolSize", executor.getCorePoolSize());
        status.put("maxPoolSize", executor.getMaxPoolSize());
        status.put("activeCount", executor.getActiveCount());
        status.put("poolSize", executor.getPoolSize());
        status.put("queueSize", executor.getThreadPoolExecutor().getQueue().size());
        status.put("completedTaskCount", executor.getThreadPoolExecutor().getCompletedTaskCount());
        status.put("taskCount", executor.getThreadPoolExecutor().getTaskCount());
        
        return status;
    }

    /**
     * 根据名称获取执行器
     */
    private ThreadPoolTaskExecutor getExecutorByName(String executorName) {
        switch (executorName.toLowerCase()) {
            case "ai":
            case "aitaskexecutor":
                return aiTaskExecutor;
            case "cache":
            case "cachecleanupexecutor":
                return cacheCleanupExecutor;
            case "db":
            case "dbtaskexecutor":
                return dbTaskExecutor;
            case "async":
            case "asynctaskexecutor":
                return asyncTaskExecutor;
            default:
                return null;
        }
    }
} 