package studio.jiangnan.domain;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "username", unique = true, nullable = false, length = 50)
    private String username;

    @Column(name = "password", nullable = false, length = 100)
    private String password;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "is_admin", nullable = false)
    private Boolean isAdmin = false;

    public void setId(Integer id) {this.id = id;}
    public void setUsername(String username){this.username = username;}
    public void setPassword(String password) {this.password = password;}
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public void setIsAdmin(Boolean isAdmin) { this.isAdmin = isAdmin; }

    public Integer getId() {return id;}
    public String getUsername() {return username;}
    public String getPassword() {return password;}
    public LocalDateTime getCreatedAt() {return createdAt;}
    public Boolean getIsAdmin() { return isAdmin; }
}
