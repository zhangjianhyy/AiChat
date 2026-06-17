package studio.jiangnan;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.annotation.Autowired;
import studio.jiangnan.service.UserService;
import studio.jiangnan.exception.UserAlreadyExistException;

@SpringBootApplication
@EnableScheduling
public class CustomerServiceOfAiApplication {

	public static void main(String[] args) {
		SpringApplication.run(CustomerServiceOfAiApplication.class, args);
	}

	@Bean
	public WebClient.Builder webClientBuilder() {
		return WebClient.builder();
	}

	@Bean
	public CommandLineRunner createRootUser(@Autowired UserService userService) {
		return args -> {
			String rootUsername = "root";
			String rootPassword = "root123456"; // 可根据需要修改
			try {
				userService.createUser(rootUsername, rootPassword, true);
				System.out.println("[初始化] 已创建root管理员账户，用户名: root，密码: " + rootPassword);
			} catch (UserAlreadyExistException e) {
				System.out.println("[初始化] root管理员账户已存在，无需重复创建。");
			} catch (Exception e) {
				System.err.println("[初始化] 创建root管理员账户失败: " + e.getMessage());
			}
		};
	}
}