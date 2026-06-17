package studio.jiangnan.util;

import java.util.concurrent.CompletableFuture;

/**
 * CompletableFuture 工具类
 * 提供 Java 8 兼容的 CompletableFuture 操作方法
 */
public class CompletableFutureUtil {

    /**
     * 创建失败的 CompletableFuture（Java 8 兼容）
     * 
     * @param exception 异常
     * @param <T> 返回类型
     * @return 失败的 CompletableFuture
     */
    public static <T> CompletableFuture<T> failedFuture(Throwable exception) {
        CompletableFuture<T> future = new CompletableFuture<>();
        future.completeExceptionally(exception);
        return future;
    }

    /**
     * 创建成功的 CompletableFuture（Java 8 兼容）
     * 
     * @param result 结果
     * @param <T> 返回类型
     * @return 成功的 CompletableFuture
     */
    public static <T> CompletableFuture<T> completedFuture(T result) {
        return CompletableFuture.completedFuture(result);
    }

    /**
     * 安全执行异步任务并处理异常
     * 
     * @param task 任务
     * @param <T> 返回类型
     * @return CompletableFuture
     */
    public static <T> CompletableFuture<T> safeAsyncTask(AsyncTask<T> task) {
        try {
            T result = task.execute();
            return completedFuture(result);
        } catch (Exception e) {
            return failedFuture(e);
        }
    }

    /**
     * 异步任务接口
     */
    @FunctionalInterface
    public interface AsyncTask<T> {
        T execute() throws Exception;
    }
} 