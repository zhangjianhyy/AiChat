package studio.jiangnan.request;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

// LoginRequest.java
public class LoginRequest {
    @NotBlank(message = "用户名不能为空")
    private String username;    // 用户ID

    @NotBlank(message = "密码不能为空")
    private String password;    // 密码

    public boolean findByUsername(String username) {
        return true;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
