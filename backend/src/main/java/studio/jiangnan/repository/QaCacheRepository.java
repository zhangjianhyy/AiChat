package studio.jiangnan.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import studio.jiangnan.domain.QaCache;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface QaCacheRepository extends JpaRepository<QaCache, Long> {
    
    /**
     * 根据问题查找缓存
     */
    List<QaCache> findByQuestion(String question);
    
    /**
     * 根据问题查找缓存（忽略会话ID）
     */
    @Query("SELECT qc FROM QaCache qc WHERE qc.question = :question AND qc.sessionId IS NULL")
    Optional<QaCache> findByQuestionIgnoreSession(@Param("question") String question);
    
    /**
     * 根据会话ID查找缓存
     */
    @Query("SELECT qc FROM QaCache qc WHERE qc.sessionId = :sessionId ORDER BY qc.createTime ASC")
    List<QaCache> findBySessionId(@Param("sessionId") String sessionId);
    
    /**
     * 根据会话ID删除缓存
     */
    @Modifying
    @Transactional
    @Query("DELETE FROM QaCache qc WHERE qc.sessionId = :sessionId")
    int deleteBySessionId(@Param("sessionId") String sessionId);
    
    /**
     * 删除与指定会话ID不符的缓存
     */
    @Modifying
    @Transactional
    @Query("DELETE FROM QaCache qc WHERE qc.sessionId IS NOT NULL AND qc.sessionId != :sessionId")
    int deleteBySessionIdNot(@Param("sessionId") String sessionId);
    
    /**
     * 删除空会话ID的缓存
     */
    @Modifying
    @Transactional
    @Query("DELETE FROM QaCache qc WHERE qc.sessionId IS NULL OR qc.sessionId = ''")
    int deleteEmptySessionIdCaches();
    
    /**
     * 查找访问次数最少的缓存记录（用于LFU失效）
     */
    @Query("SELECT qc FROM QaCache qc ORDER BY qc.accessCount ASC, qc.lastAccessTime ASC")
    List<QaCache> findLeastFrequentlyUsed();
    
    /**
     * 查找超过指定时间的缓存记录（用于时间失效）
     */
    @Query("SELECT qc FROM QaCache qc WHERE qc.lastAccessTime < :expireTime")
    List<QaCache> findExpiredCache(@Param("expireTime") LocalDateTime expireTime);
    
    /**
     * 获取缓存总数
     */
    @Query("SELECT COUNT(qc) FROM QaCache qc")
    long getCacheCount();
    
    /**
     * 根据访问次数范围查找缓存
     */
    @Query("SELECT qc FROM QaCache qc WHERE qc.accessCount BETWEEN :minCount AND :maxCount ORDER BY qc.accessCount DESC")
    List<QaCache> findByAccessCountRange(@Param("minCount") Integer minCount, @Param("maxCount") Integer maxCount);
    
    /**
     * 查找访问次数最少的N条记录（用于删除）
     */
    @Query("SELECT qc FROM QaCache qc ORDER BY qc.accessCount ASC, qc.lastAccessTime ASC")
    List<QaCache> findLeastFrequentlyUsedForDeletion();
} 