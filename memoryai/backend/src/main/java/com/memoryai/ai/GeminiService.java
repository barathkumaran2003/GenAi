package com.memoryai.ai;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import java.util.*;
@Service
public class GeminiService {
 private final String apiKey,model;
 private final WebClient client=WebClient.builder().build();
 public GeminiService(@Value("${app.gemini.api-key}")String apiKey,@Value("${app.gemini.model}")String model){this.apiKey=apiKey;this.model=model;}
 public String generate(String system,String context,String message){
  if(apiKey==null||apiKey.isBlank()) return "AI provider is not configured. Set GEMINI_API_KEY to enable responses.";
  Map<String,Object> body=Map.of("system_instruction",Map.of("parts",List.of(Map.of("text",system))),
   "contents",List.of(Map.of("role","user","parts",List.of(Map.of("text",context+"\n\nUser: "+message)))));
  try {
   Map<?,?> response=client.post().uri("https://generativelanguage.googleapis.com/v1beta/models/"+model+":generateContent?key="+apiKey)
    .contentType(MediaType.APPLICATION_JSON).bodyValue(body).retrieve().bodyToMono(Map.class).block(java.time.Duration.ofSeconds(60));
   List<?> candidates=(List<?>)response.get("candidates"); if(candidates==null||candidates.isEmpty()) return "No response was generated.";
   Map<?,?> candidate=(Map<?,?>)candidates.get(0); Map<?,?> content=(Map<?,?>)candidate.get("content");List<?> parts=(List<?>)content.get("parts");
   return parts.stream().map(p->((Map<?,?>)p).get("text")).filter(Objects::nonNull).map(Object::toString).reduce("",(a,b)->a+b);
  }catch(Exception e){throw new IllegalStateException("Gemini request failed: "+e.getMessage(),e);}
 }
}
