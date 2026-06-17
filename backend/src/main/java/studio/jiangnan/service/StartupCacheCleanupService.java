package studio.jiangnan.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Service;
import studio.jiangnan.repository.QaCacheRepository;
import studio.jiangnan.repository.QaHistoryRepository;

/**
 * 启动时缓存清理服务
 * 在应用启动时执行缓存清理任务
 */
@Service
public class StartupCacheCleanupService implements ApplicationRunner {

    @Autowired
    private QaCacheRepository qaCacheRepository;

    @Autowired
    private QaHistoryRepository qaHistoryRepository;

    @Autowired
    private CacheService cacheService;

    @Value("${startup.cache.cleanup.enabled:true}")
    private boolean cleanupEnabled;

    @Value("${startup.cache.cleanup.mode:clear_all}")
    private String cleanupMode;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (!cleanupEnabled) {
            System.out.println("=== 启动时缓存清理已禁用 ===");
            return;
        }

        System.out.println("=== 应用启动，开始执行缓存清理任务 ===");
        System.out.println("清理模式: " + cleanupMode);
        
        try {
            // 根据配置执行不同的清理模式
            switch (cleanupMode.toLowerCase()) {
                case "clear_all":
                    clearAllCache();
                    break;
                case "clear_expired":
                    clearExpiredCache();
                    break;
                case "clear_empty_session":
                    clearEmptySessionCache();
                    break;
                default:
                    System.out.println("未知的清理模式: " + cleanupMode + "，跳过清理");
                    break;
            }
            
            // 输出清理结果
            printCleanupResults();
            
            System.out.println("=== 启动时缓存清理完成 ===");
            
        } catch (Exception e) {
            System.err.println("=== 启动时缓存清理失败: " + e.getMessage() + " ===");
        }
    }

    /**
     * 清空所有缓存
     */
    private void clearAllCache() {
        try {
            System.out.println("开始清空所有缓存...");
            
            // 使用缓存服务清空所有缓存
            cacheService.clearAllCache();
            
            System.out.println("所有缓存已清空");
            
        } catch (Exception e) {
            System.err.println("清空缓存失败: " + e.getMessage());
        }
    }

    /**
     * 清理过期缓存
     */
    private void clearExpiredCache() {
        try {
            System.out.println("开始清理过期缓存...");
            
            // 使用缓存服务清理过期缓存
            cacheService.performTimeExpirationCleanup();
            
            System.out.println("过期缓存清理完成");
            
        } catch (Exception e) {
            System.err.println("清理过期缓存失败: " + e.getMessage());
        }
    }

    /**
     * 清理空会话ID缓存
     */
    private void clearEmptySessionCache() {
        try {
            System.out.println("开始清理空会话ID缓存...");
            
            // 使用缓存服务清理空会话ID缓存
            cacheService.deleteEmptySessionIdCaches();
            
            System.out.println("空会话ID缓存清理完成");
            
        } catch (Exception e) {
            System.err.println("清理空会话ID缓存失败: " + e.getMessage());
        }
    }

    /**
     * 输出清理结果
     */
    private void printCleanupResults() {
        try {
            long cacheCount = qaCacheRepository.count();
            long historyCount = qaHistoryRepository.count();
            
            System.out.println("=== 清理后统计信息 ===");
            System.out.println("缓存记录数: " + cacheCount);
            System.out.println("历史记录数: " + historyCount);
            System.out.println("=====================");
            
        } catch (Exception e) {
            System.err.println("获取统计信息失败: " + e.getMessage());
        }
    }
} 