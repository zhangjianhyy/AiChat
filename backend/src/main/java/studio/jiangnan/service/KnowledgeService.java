package studio.jiangnan.service;

import studio.jiangnan.domain.Knowledge;

import java.util.List;

public interface KnowledgeService {
    
    /**
     * 创建知识条目
     */
    Knowledge createKnowledge(String question, String answer);
    
    /**
     * 更新知识条目
     */
    Knowledge updateKnowledge(Long id, String question, String answer);
    
    /**
     * 删除知识条目（软删除）
     */
    void deleteKnowledge(Long id);
    
    /**
     * 根据ID获取知识条目
     */
    Knowledge getKnowledgeById(Long id);
    
    /**
     * 获取所有知识条目
     */
    List<Knowledge> getAllKnowledge();
    
    /**
     * 搜索知识条目
     */
    List<Knowledge> searchKnowledge(String keyword);
    
    /**
     * 从问答历史导入知识
     */
    int importFromHistory();
    
    /**
     * 检查问题是否已存在
     */
    boolean existsByQuestion(String question);
} 