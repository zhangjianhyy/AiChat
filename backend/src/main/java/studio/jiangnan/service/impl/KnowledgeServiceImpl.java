package studio.jiangnan.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import studio.jiangnan.domain.Knowledge;
import studio.jiangnan.domain.QaHistory;
import studio.jiangnan.repository.KnowledgeRepository;
import studio.jiangnan.repository.QaHistoryRepository;
import studio.jiangnan.service.KnowledgeService;

import java.util.List;

@Service
public class KnowledgeServiceImpl implements KnowledgeService {
    
    @Autowired
    private KnowledgeRepository knowledgeRepository;
    
    @Autowired
    private QaHistoryRepository qaHistoryRepository;
    
    @Override
    public Knowledge createKnowledge(String question, String answer) {
        // 检查问题是否已存在
        if (existsByQuestion(question)) {
            throw new RuntimeException("问题已存在，无法重复创建");
        }
        
        Knowledge knowledge = new Knowledge(question, answer);
        return knowledgeRepository.save(knowledge);
    }
    
    @Override
    public Knowledge updateKnowledge(Long id, String question, String answer) {
        Knowledge knowledge = getKnowledgeById(id);
        if (knowledge == null) {
            throw new RuntimeException("知识条目不存在");
        }
        
        // 检查问题是否与其他条目重复
        if (!question.equals(knowledge.getQuestion()) && existsByQuestion(question)) {
            throw new RuntimeException("问题已存在，无法更新");
        }
        
        knowledge.updateContent(question, answer);
        return knowledgeRepository.save(knowledge);
    }
    
    @Override
    public void deleteKnowledge(Long id) {
        Knowledge knowledge = getKnowledgeById(id);
        if (knowledge != null) {
            knowledge.setIsActive(false);
            knowledgeRepository.save(knowledge);
        }
    }
    
    @Override
    public Knowledge getKnowledgeById(Long id) {
        return knowledgeRepository.findById(id).orElse(null);
    }
    
    @Override
    public List<Knowledge> getAllKnowledge() {
        return knowledgeRepository.findAllActive();
    }
    
    @Override
    public List<Knowledge> searchKnowledge(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllKnowledge();
        }
        return knowledgeRepository.searchByQuestionOrAnswer(keyword.trim());
    }
    
    @Override
    public int importFromHistory() {
        List<QaHistory> allHistory = qaHistoryRepository.findAll();
        int importedCount = 0;
        
        for (QaHistory history : allHistory) {
            try {
                // 检查是否已存在相同问题
                if (!existsByQuestion(history.getQuestion())) {
                    Knowledge knowledge = new Knowledge(
                        history.getQuestion(),
                        history.getAnswer()
                    );
                    knowledgeRepository.save(knowledge);
                    importedCount++;
                }
            } catch (Exception e) {
                System.err.println("导入历史记录失败: " + e.getMessage());
            }
        }
        
        return importedCount;
    }
    
    @Override
    public boolean existsByQuestion(String question) {
        return knowledgeRepository.existsByQuestion(question);
    }
} 