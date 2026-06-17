package studio.jiangnan.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfigurationSource;

// Password加密配置
@Configuration
@EnableWebSecurity // 显式启用Web安全配置
public class SecurityConfig {

    @Autowired
    private CorsConfigurationSource corsConfigurationSource;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // 允许/api/auth/**匿名访问，关闭csrf和表单登录
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf().disable()
                .cors().configurationSource(corsConfigurationSource).and() // 使用自定义CORS配置
                .authorizeRequests()
                .antMatchers(
                        "/api/auth/**",
                        "/api/auth/login",
                        "/api/auth/register",
                        "/api/auth/logout",
                        // 添加聊天接口放行
                        "/api/chat/send",
                        "/api/chat/stream",
                        "/api/chat/history",
                        "/api/chat/context",
                        "/api/chat/stats",
                        "/api/chat/sessions",
                        "/api/chat/session",
                        "/api/chat/new-session",
                        "/api/chat/switch-session",
                        "/api/chat/clear-session-cache",
                        "/api/chat/clear-all-session-caches",
                        "/api/chat/clear-other-session-caches",
                        "/api/chat/clear-empty-session-caches",
                        "/api/chat/clear-duplicate-caches",
                        "/api/chat/cache-status",
                        "/api/chat/test-cache-save",
                        "/api/chat/save-qa", // 新增放行
                        // 添加线程池接口放行
                        "/api/thread-pool/**",
                        // 添加缓存清理接口放行
                        "/api/cache-cleanup/**",
                        // 添加知识库接口放行
                        "/api/knowledge/**",
                        // 添加测试接口放行
                        "/api/test/**",
                        "/index.html",
                        "/",
                        "/chat.html",
                        "/css/**",
                        "/js/**",
                        "/img/**"
                ).permitAll() // 放行认证接口和静态资源
                .anyRequest().authenticated()
                .and()
                .formLogin().disable(); // 禁用默认登录页
        return http.build();

    }
}
