package studio.jiangnan.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import studio.jiangnan.response.ApiResponse;
import studio.jiangnan.service.CacheService;

import java.util.HashMap;
import java.util.Map;

/**
 * 缓存清理控制器
 * 提供手动触发缓存清理的API
 */
@RestController
@RequestMapping("/api/cache-cleanup")
public class CacheCleanupController {

    @Autowired
    private CacheService cacheService;

    /**
     * 清空所有缓存
     */
    @PostMapping("/clear-all")
    public ApiResponse clearAllCache() {
        try {
            cacheService.clearAllCache();
            return ApiResponse.success("所有缓存已清空", null);
        } catch (Exception e) {
            return ApiResponse.fail("清空缓存失败: " + e.getMessage());
        }
    }

    /**
     * 清理过期缓存
     */
    @PostMapping("/clear-expired")
    public ApiResponse clearExpiredCache() {
        try {
            cacheService.performTimeExpirationCleanup();
            return ApiResponse.success("过期缓存清理完成", null);
        } catch (Exception e) {
            return ApiResponse.fail("清理过期缓存失败: " + e.getMessage());
        }
    }

    /**
     * 清理空会话ID缓存
     */
    @PostMapping("/clear-empty-session")
    public ApiResponse clearEmptySessionCache() {
        try {
            cacheService.deleteEmptySessionIdCaches();
            return ApiResponse.success("空会话ID缓存清理完成", null);
        } catch (Exception e) {
            return ApiResponse.fail("清理空会话ID缓存失败: " + e.getMessage());
        }
    }

    /**
     * 执行LFU缓存清理
     */
    @PostMapping("/clear-lfu")
    public ApiResponse clearLFUCache() {
        try {
            cacheService.performLFUCleanup();
            return ApiResponse.success("LFU缓存清理完成", null);
        } catch (Exception e) {
            return ApiResponse.fail("LFU缓存清理失败: " + e.getMessage());
        }
    }

    /**
     * 清理重复缓存
     */
    @PostMapping("/clear-duplicate")
    public ApiResponse clearDuplicateCache() {
        try {
            cacheService.cleanupDuplicateCaches();
            return ApiResponse.success("重复缓存清理完成", null);
        } catch (Exception e) {
            return ApiResponse.fail("清理重复缓存失败: " + e.getMessage());
        }
    }

    /**
     * 获取缓存统计信息
     */
    @GetMapping("/stats")
    public ApiResponse getCacheStats() {
        try {
            CacheService.CacheStats stats = cacheService.getCacheStats();
            Map<String, Object> data = new HashMap<>();
            data.put("totalCount", stats.getTotalCacheCount());
            data.put("hitCount", stats.getHitCount());
            data.put("missCount", stats.getMissCount());
            
            return ApiResponse.success("缓存统计信息获取成功", data);
        } catch (Exception e) {
            return ApiResponse.fail("获取缓存统计失败: " + e.getMessage());
        }
    }

    /**
     * 执行所有清理任务
     */
    @PostMapping("/clear-all-tasks")
    public ApiResponse clearAllTasks() {
        try {
            Map<String, Object> results = new HashMap<>();
            
            // 清理过期缓存
            cacheService.performTimeExpirationCleanup();
            results.put("expiredCleaned", true);
            
            // 清理空会话ID缓存
            cacheService.deleteEmptySessionIdCaches();
            results.put("emptySessionCleaned", true);
            
            // 执行LFU清理
            cacheService.performLFUCleanup();
            results.put("lfuCleaned", true);
            
            // 清理重复缓存
            cacheService.cleanupDuplicateCaches();
            results.put("duplicateCleaned", true);
            
            return ApiResponse.success("所有缓存清理任务执行完成", results);
        } catch (Exception e) {
            return ApiResponse.fail("执行缓存清理任务失败: " + e.getMessage());
        }
    }
} 