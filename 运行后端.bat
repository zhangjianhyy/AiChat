@echo off
chcp 65001 >nul
echo ========================================
echo   CustomerServiceOfAI 构建并启动脚本
echo ========================================
echo.

echo 步骤1: 清理并编译项目...
call mvn clean compile
if %errorlevel% neq 0 (
    echo 编译失败！请检查错误信息。
    pause
    exit /b 1
)
echo 编译成功！
echo.

echo 步骤2: 启动Spring Boot应用程序...
echo 应用程序将在 http://localhost:8081 运行
echo 前端页面: http://localhost:8081/auth.html
echo 聊天页面: http://localhost:8081/chat.html
echo.
echo 按 Ctrl+C 停止应用程序
echo.

call mvn spring-boot:run

echo.
echo 应用程序已停止
pause 