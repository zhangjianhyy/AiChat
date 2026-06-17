package studio.jiangnan.request;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

// RegisterRequest.java
public class RegisterRequest {
    @NotBlank(message = "用户名不能为空")
    @Size(min=2, max=20, message = "用户名长度需在2-20位之间")
    private String username;   // 昵称

    @NotBlank(message = "密码不能为空")
    @Size(min=6, max=20, message = "密码长度需在6-20位之间")
    private String password;    // 密码

    public String getUsername() {return username;}
    public String getPassword() {return password;}

    public void setUsername(String username) {this.username = username;}
    public void setPassword(String password) {this.password = password;}

}
