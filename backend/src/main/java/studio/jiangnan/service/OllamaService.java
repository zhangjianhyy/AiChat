package studio.jiangnan.service;

import org.springframework.http.*;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.RequestCallback;
import org.springframework.web.client.ResponseExtractor;
import org.springframework.web.client.RestTemplate;
import reactor.core.publisher.Flux;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

@Service
public class OllamaService {
    private static final String OLLAMA_URL = "http://localhost:11434/api/chat";
    private static final String DEFAULT_MODEL = "deepseek-r1";

    public String chatWithOllama(String model, String userMessage) {
        if (model == null || model.trim().isEmpty()) {
            model = DEFAULT_MODEL;
        }
        RestTemplate restTemplate = new RestTemplate();
        Map<String, Object> request = new HashMap<>();
        request.put("model", model);
        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", userMessage);
        messages.add(userMsg);
        request.put("messages", messages);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);
        ResponseEntity<Map> response = restTemplate.postForEntity(OLLAMA_URL, entity, Map.class);
        Map message = (Map) response.getBody().get("message");
        return (String) message.get("content");
    }

    public Flux<String> streamChatWithOllama(String model, String userMessage) {
        if (model == null || model.trim().isEmpty()) {
            model = DEFAULT_MODEL;
        }
        RestTemplate restTemplate = new RestTemplate();
        Map<String, Object> request = new HashMap<>();
        request.put("model", model);
        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", userMessage);
        messages.add(userMsg);
        request.put("messages", messages);
        request.put("stream", true); // 启用流式输出
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);
        ObjectMapper mapper = new ObjectMapper();
        return Flux.create(sink -> {
            try {
                restTemplate.execute(OLLAMA_URL, HttpMethod.POST, clientHttpRequest -> {
                    // 设置请求体
                    new org.springframework.http.converter.json.MappingJackson2HttpMessageConverter()
                        .write(request, MediaType.APPLICATION_JSON, clientHttpRequest);
                }, (ResponseExtractor<Void>) clientHttpResponse -> {
                    try (BufferedReader reader = new BufferedReader(new InputStreamReader(clientHttpResponse.getBody(), StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            if (line.trim().isEmpty()) continue;
                            Map msg = mapper.readValue(line, Map.class);
                            if (msg.containsKey("message")) {
                                Map message = (Map) msg.get("message");
                                String content = (String) message.get("content");
                                if (content != null && !content.isEmpty()) {
                                    sink.next(content);
                                }
                            }
                        }
                        sink.complete();
                    } catch (Exception e) {
                        sink.error(e);
                    }
                    return null;
                });
            } catch (Exception e) {
                sink.error(e);
            }
        });
    }
} 