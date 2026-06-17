package studio.jiangnan.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import studio.jiangnan.domain.QaHistory;
import java.util.List;

@Repository
public interface QaHistoryRepository extends JpaRepository<QaHistory, Long> {
    // 按时间升序查询用户的所有历史记录
    List<QaHistory> findByUserIdOrderByAskTimeAsc(Integer userId);
    
    // 按时间倒序查询用户的所有历史记录
    List<QaHistory> findByUserIdOrderByAskTimeDesc(Integer userId);
    
    // 查询用户最近N条历史记录
    @Query("SELECT q FROM QaHistory q WHERE q.userId = :userId ORDER BY q.askTime DESC")
    List<QaHistory> findRecentHistoryByUserId(@Param("userId") Integer userId, org.springframework.data.domain.Pageable pageable);
    
    // 查询用户指定时间范围内的历史记录
    @Query("SELECT q FROM QaHistory q WHERE q.userId = :userId AND q.askTime >= :startTime ORDER BY q.askTime ASC")
    List<QaHistory> findHistoryByUserIdAndTimeRange(@Param("userId") Integer userId, @Param("startTime") java.time.LocalDateTime startTime);
    
    // 统计用户的历史记录数量
    long countByUserId(Integer userId);
    
    // 按会话ID查询历史记录
    List<QaHistory> findByUserIdAndSessionIdOrderByAskTimeAsc(Integer userId, String sessionId);
    
    // 查询用户的所有会话ID
    @Query("SELECT DISTINCT q.sessionId FROM QaHistory q WHERE q.userId = :userId")
    List<String> findSessionIdsByUserId(@Param("userId") Integer userId);
    
    // 查询会话的第一条记录（用于会话标题）
    @Query("SELECT q FROM QaHistory q WHERE q.userId = :userId AND q.sessionId = :sessionId ORDER BY q.askTime ASC")
    List<QaHistory> findSessionHistory(@Param("userId") Integer userId, @Param("sessionId") String sessionId);
} 