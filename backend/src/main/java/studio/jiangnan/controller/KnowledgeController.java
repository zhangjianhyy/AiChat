package studio.jiangnan.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import studio.jiangnan.domain.Knowledge;
import studio.jiangnan.response.ApiResponse;
import studio.jiangnan.service.KnowledgeService;
import studio.jiangnan.service.CacheService;
import studio.jiangnan.repository.UserRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/knowledge")
@CrossOrigin(origins = {"http://127.0.0.1:8888", "http://localhost:8888"})
public class KnowledgeController {
    
    @Autowired
    private KnowledgeService knowledgeService;
    
    @Autowired
    private CacheService cacheService;
    
    @Autowired
    private UserRepository userRepository;
    
    /**
     * 获取所有知识条目
     */
    @GetMapping("/list")
    public ApiResponse getAllKnowledge() {
        try {
            List<Knowledge> knowledgeList = knowledgeService.getAllKnowledge();
            Map<String, Object> data = new HashMap<>();
            data.put("knowledgeList", knowledgeList);
            data.put("total", knowledgeList.size());
            return ApiResponse.success("获取知识库列表成功", data);
        } catch (Exception e) {
            return ApiResponse.fail("获取知识库列表失败: " + e.getMessage());
        }
    }
    
    /**
     * 搜索知识条目
     */
    @GetMapping("/search")
    public ApiResponse searchKnowledge(@RequestParam String keyword) {
        try {
            List<Knowledge> knowledgeList = knowledgeService.searchKnowledge(keyword);
            Map<String, Object> data = new HashMap<>();
            data.put("knowledgeList", knowledgeList);
            data.put("total", knowledgeList.size());
            data.put("keyword", keyword);
            return ApiResponse.success("搜索知识库成功", data);
        } catch (Exception e) {
            return ApiResponse.fail("搜索知识库失败: " + e.getMessage());
        }
    }
    
    /**
     * 创建知识条目
     */
    @PostMapping("/create")
    public ApiResponse createKnowledge(@RequestBody Map<String, String> request) {
        try {
            Integer userId = request.containsKey("userId") ? Integer.valueOf(request.get("userId")) : null;
            // 新增调试日志
            System.out.println("[DEBUG] createKnowledge userId: " + userId);
            if (userId != null) {
                boolean isAdmin = userRepository.findById(userId).map(u -> Boolean.TRUE.equals(u.getIsAdmin())).orElse(false);
                System.out.println("[DEBUG] userId=" + userId + " isAdmin=" + isAdmin);
            }
            if (userId == null || !isAdmin(userId)) {
                return ApiResponse.fail("无权限：仅管理员可新建知识条目");
            }
            String question = request.get("question");
            String answer = request.get("answer");
            
            if (question == null || question.trim().isEmpty()) {
                return ApiResponse.fail("问题不能为空");
            }
            if (answer == null || answer.trim().isEmpty()) {
                return ApiResponse.fail("答案不能为空");
            }
            
            Knowledge knowledge = knowledgeService.createKnowledge(question, answer);
            
            // 自动将新知识添加到缓存
            cacheService.saveCache(question, answer);
            
            Map<String, Object> data = new HashMap<>();
            data.put("knowledge", knowledge);
            return ApiResponse.success("创建知识条目成功", data);
        } catch (Exception e) {
            return ApiResponse.fail("创建知识条目失败: " + e.getMessage());
        }
    }
    
    /**
     * 更新知识条目
     */
    @PostMapping("/update")
    public ApiResponse updateKnowledge(@RequestBody Map<String, Object> request) {
        try {
            Integer userId = request.containsKey("userId") ? Integer.valueOf(request.get("userId").toString()) : null;
            if (userId == null || !isAdmin(userId)) {
                return ApiResponse.fail("无权限：仅管理员可编辑知识条目");
            }
            Long id = Long.valueOf(request.get("id").toString());
            String question = (String) request.get("question");
            String answer = (String) request.get("answer");
            
            if (question == null || question.trim().isEmpty()) {
                return ApiResponse.fail("问题不能为空");
            }
            if (answer == null || answer.trim().isEmpty()) {
                return ApiResponse.fail("答案不能为空");
            }
            
            Knowledge knowledge = knowledgeService.updateKnowledge(id, question, answer);
            
            // 自动更新缓存
            cacheService.saveCache(question, answer);
            
            Map<String, Object> data = new HashMap<>();
            data.put("knowledge", knowledge);
            return ApiResponse.success("更新知识条目成功", data);
        } catch (Exception e) {
            return ApiResponse.fail("更新知识条目失败: " + e.getMessage());
        }
    }
    
    /**
     * 删除知识条目
     */
    @PostMapping("/delete")
    public ApiResponse deleteKnowledge(@RequestBody Map<String, Object> request) {
        try {
            Integer userId = request.containsKey("userId") ? Integer.valueOf(request.get("userId").toString()) : null;
            if (userId == null || !isAdmin(userId)) {
                return ApiResponse.fail("无权限：仅管理员可删除知识条目");
            }
            Long id = Long.valueOf(request.get("id").toString());
            knowledgeService.deleteKnowledge(id);
            Map<String, Object> data = new HashMap<>();
            data.put("message", "删除知识条目成功");
            return ApiResponse.success("删除知识条目成功", data);
        } catch (Exception e) {
            return ApiResponse.fail("删除知识条目失败: " + e.getMessage());
        }
    }
    
    /**
     * 从历史记录导入知识
     */
    @PostMapping("/import")
    public ApiResponse importFromHistory(@RequestBody(required = false) Map<String, Object> request, @RequestParam(required = false) Integer userIdParam) {
        try {
            Integer userId = null;
            if (request != null && request.containsKey("userId")) {
                userId = Integer.valueOf(request.get("userId").toString());
            } else if (userIdParam != null) {
                userId = userIdParam;
            }
            if (userId == null || !isAdmin(userId)) {
                return ApiResponse.fail("无权限：仅管理员可导入历史记录");
            }
            int importedCount = knowledgeService.importFromHistory();
            Map<String, Object> data = new HashMap<>();
            data.put("importedCount", importedCount);
            data.put("message", "从历史记录导入知识成功，共导入 " + importedCount + " 条记录");
            return ApiResponse.success("导入知识成功", data);
        } catch (Exception e) {
            return ApiResponse.fail("导入知识失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取知识条目详情
     */
    @GetMapping("/detail")
    public ApiResponse getKnowledgeDetail(@RequestParam Long id) {
        try {
            Knowledge knowledge = knowledgeService.getKnowledgeById(id);
            if (knowledge == null) {
                return ApiResponse.fail("知识条目不存在");
            }
            Map<String, Object> data = new HashMap<>();
            data.put("knowledge", knowledge);
            return ApiResponse.success("获取知识条目详情成功", data);
        } catch (Exception e) {
            return ApiResponse.fail("获取知识条目详情失败: " + e.getMessage());
        }
    }

    // 工具方法：判断用户是否为管理员
    private boolean isAdmin(Integer userId) {
        return userId != null && userRepository.findById(userId).map(u -> Boolean.TRUE.equals(u.getIsAdmin())).orElse(false);
    }
} 