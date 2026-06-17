package studio.jiangnan.domain;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "qa_cache")
public class QaCache {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false, length = 1000)
    private String question;
    
    @Column(nullable = false, length = 4000)
    private String answer;
    
    @Column(nullable = false)
    private Integer accessCount = 0;
    
    @Column(nullable = false)
    private LocalDateTime lastAccessTime;
    
    @Column(nullable = false)
    private LocalDateTime createTime;
    
    @Column(nullable = false)
    private LocalDateTime updateTime;
    
    @Column(length = 100)
    private String sessionId;
    
    // 构造函数
    public QaCache() {
        this.createTime = LocalDateTime.now();
        this.updateTime = LocalDateTime.now();
        this.lastAccessTime = LocalDateTime.now();
    }
    
    public QaCache(String question, String answer) {
        this();
        this.question = question;
        this.answer = answer;
    }
    
    public QaCache(String question, String answer, String sessionId) {
        this();
        this.question = question;
        this.answer = answer;
        this.sessionId = sessionId;
    }
    
    // Getter和Setter方法
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public String getQuestion() {
        return question;
    }
    
    public void setQuestion(String question) {
        this.question = question;
    }
    
    public String getAnswer() {
        return answer;
    }
    
    public void setAnswer(String answer) {
        this.answer = answer;
    }
    
    public Integer getAccessCount() {
        return accessCount;
    }
    
    public void setAccessCount(Integer accessCount) {
        this.accessCount = accessCount;
    }
    
    public LocalDateTime getLastAccessTime() {
        return lastAccessTime;
    }
    
    public void setLastAccessTime(LocalDateTime lastAccessTime) {
        this.lastAccessTime = lastAccessTime;
    }
    
    public LocalDateTime getCreateTime() {
        return createTime;
    }
    
    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
    
    public LocalDateTime getUpdateTime() {
        return updateTime;
    }
    
    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }
    
    public String getSessionId() {
        return sessionId;
    }
    
    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }
    
    // 增加访问次数
    public void incrementAccessCount() {
        this.accessCount++;
        this.lastAccessTime = LocalDateTime.now();
        this.updateTime = LocalDateTime.now();
    }
} 