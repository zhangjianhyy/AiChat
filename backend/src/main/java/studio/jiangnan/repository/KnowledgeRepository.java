package studio.jiangnan.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import studio.jiangnan.domain.Knowledge;

import java.util.List;
import java.util.Optional;

@Repository
public interface KnowledgeRepository extends JpaRepository<Knowledge, Long> {
    
    /**
     * 根据问题查找知识（精确匹配）
     */
    Optional<Knowledge> findByQuestion(String question);
    
    /**
     * 根据问题模糊搜索
     */
    @Query("SELECT k FROM Knowledge k WHERE k.question LIKE %:keyword% AND k.isActive = true")
    List<Knowledge> findByQuestionContaining(@Param("keyword") String keyword);
    
    /**
     * 根据答案模糊搜索
     */
    @Query("SELECT k FROM Knowledge k WHERE k.answer LIKE %:keyword% AND k.isActive = true")
    List<Knowledge> findByAnswerContaining(@Param("keyword") String keyword);
    
    /**
     * 查找所有活跃的知识
     */
    @Query("SELECT k FROM Knowledge k WHERE k.isActive = true ORDER BY k.updateTime DESC")
    List<Knowledge> findAllActive();
    
    /**
     * 根据问题或答案搜索
     */
    @Query("SELECT k FROM Knowledge k WHERE (k.question LIKE %:keyword% OR k.answer LIKE %:keyword%) AND k.isActive = true")
    List<Knowledge> searchByQuestionOrAnswer(@Param("keyword") String keyword);
    
    /**
     * 检查问题是否已存在
     */
    @Query("SELECT COUNT(k) > 0 FROM Knowledge k WHERE k.question = :question AND k.isActive = true")
    boolean existsByQuestion(@Param("question") String question);
} 