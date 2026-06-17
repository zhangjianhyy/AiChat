package studio.jiangnan.domain;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "qa_history")
public class QaHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Integer userId;

    @Column(name = "session_id", nullable = false)
    private String sessionId;

    @Column(name = "question", nullable = false, length = 1024)
    private String question;

    @Column(name = "answer", nullable = false, length = 2048)
    private String answer;

    @Column(name = "ask_time", nullable = false)
    private LocalDateTime askTime = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }
    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }
    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }
    public String getAnswer() { return answer; }
    public void setAnswer(String answer) { this.answer = answer; }
    public LocalDateTime getAskTime() { return askTime; }
    public void setAskTime(LocalDateTime askTime) { this.askTime = askTime; }
} 