package studio.jiangnan.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import studio.jiangnan.domain.User;
import studio.jiangnan.exception.UserAlreadyExistException;
import studio.jiangnan.repository.UserRepository;

import javax.security.sasl.AuthenticationException;
import java.util.Optional;

// UserService.java
@Service
public class UserService {
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    public User authenticate(String username, String password)
            throws AuthenticationException {

        return userRepository.findByUsername(username)
                .filter(user -> passwordEncoder.matches(password, user.getPassword()))
                .orElseThrow(() -> new BadCredentialsException("用户名或密码错误"));
    }

    public User createUser(String username, String password)
            throws UserAlreadyExistException {
        return createUser(username, password, false);
    }

    public User createUser(String username, String password, boolean isAdmin)
            throws UserAlreadyExistException {

        if (userRepository.existsByUsername(username)) {
            throw new UserAlreadyExistException("用户名已存在");
        }

        User newUser = new User();
        newUser.setUsername(username);
        newUser.setPassword(passwordEncoder.encode(password));
        newUser.setIsAdmin(isAdmin);
        return userRepository.save(newUser);
    }
}
