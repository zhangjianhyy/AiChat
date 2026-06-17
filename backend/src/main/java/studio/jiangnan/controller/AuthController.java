package studio.jiangnan.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.*;
import studio.jiangnan.domain.User;
import studio.jiangnan.repository.UserRepository;
import studio.jiangnan.repository.QaHistoryRepository;
import studio.jiangnan.service.CacheService;
import studio.jiangnan.request.LoginRequest;
import studio.jiangnan.request.RegisterRequest;
import studio.jiangnan.response.ApiResponse;
import studio.jiangnan.service.UserService;
import javax.security.sasl.AuthenticationException;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import studio.jiangnan.domain.QaCache;

// AuthController.java
@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = {"http://127.0.0.1:8888", "http://localhost:8888"}) // 允许前端跨域访问
public class AuthController {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CacheService cacheService;
    
    @Autowired
    private QaHistoryRepository qaHistoryRepository;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse> login(@RequestBody LoginRequest request) {
        try {
            // 1. 验证登录凭证
            User user = userService.authenticate(request.getUsername(), request.getPassword());

            // 3. 返回成功响应
            Map<String, Object> data = new HashMap<>();
            data.put("userId", user.getId());
            data.put("username", user.getUsername());

            return ResponseEntity.ok(new ApiResponse(true, "登录成功", data));
        } catch (BadCredentialsException e) {
            // 捕获用户名或密码错误
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse(false, "用户名或密码错误", null));
        } catch (AuthenticationException e) {
            throw new RuntimeException(e);
        }
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse> register(@RequestBody RegisterRequest request) {
            // 1. 创建用户
            User newUser = userService.createUser(
                    request.getUsername(),
                    request.getPassword()
            );

            // 3. 返回成功响应
            Map<String, Object> data = new HashMap<>();
            data.put("userId", newUser.getId());
            data.put("username", newUser.getUsername());

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(new ApiResponse(true, "注册成功", data));
    }
    
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse> logout(@RequestParam Integer userId) {
        try {
            System.out.println("=== 用户退出登录，清除缓存 ===");
            System.out.println("用户ID: " + userId);
            
            if (userId == null) {
                return ResponseEntity.ok(new ApiResponse(true, "退出成功", null));
            }
            
            // 获取用户的所有会话ID
            List<String> sessionIds = qaHistoryRepository.findSessionIdsByUserId(userId);
            System.out.println("用户会话数量: " + sessionIds.size());
            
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
            
            System.out.println("用户退出登录，共清除 " + totalDeleted + " 条缓存记录");
            System.out.println("=== 退出登录缓存清除完成 ===");
            
            Map<String, Object> data = new HashMap<>();
            data.put("userId", userId);
            data.put("clearedSessions", sessionIds.size());
            data.put("clearedCaches", totalDeleted);
            
            return ResponseEntity.ok(new ApiResponse(true, "退出成功，已清除所有缓存", data));
        } catch (Exception e) {
            System.err.println("退出登录时清除缓存失败: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.ok(new ApiResponse(true, "退出成功", null));
        }
    }
}
