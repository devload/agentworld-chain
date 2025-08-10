package com.agentworld.llm.ports;

import com.agentworld.domain.Task;
import java.util.concurrent.CompletableFuture;

/**
 * LLM Provider 인터페이스
 * 다양한 LLM 서비스(Claude, GPT, etc)를 통합하여 사용할 수 있게 합니다.
 */
public interface LLMProvider {
    
    /**
     * LLM을 통해 작업을 실행합니다.
     * 
     * @param task 실행할 작업
     * @param systemPrompt 시스템 프롬프트
     * @param userPrompt 사용자 프롬프트
     * @return 작업 실행 결과
     */
    CompletableFuture<LLMResponse> execute(Task task, String systemPrompt, String userPrompt);
    
    /**
     * 대화형 세션을 시작합니다.
     * 
     * @param sessionId 세션 ID
     * @param systemPrompt 시스템 프롬프트
     * @return 세션 컨텍스트
     */
    CompletableFuture<LLMSession> startSession(String sessionId, String systemPrompt);
    
    /**
     * 세션에 메시지를 보냅니다.
     * 
     * @param session 세션 컨텍스트
     * @param message 보낼 메시지
     * @return 응답
     */
    CompletableFuture<LLMResponse> sendMessage(LLMSession session, String message);
    
    /**
     * 세션을 종료합니다.
     * 
     * @param session 세션 컨텍스트
     */
    void endSession(LLMSession session);
    
    /**
     * Provider 이름을 반환합니다.
     */
    String getName();
    
    /**
     * Provider가 사용 가능한지 확인합니다.
     */
    boolean isAvailable();
    
    /**
     * 현재 사용량 정보를 반환합니다.
     */
    LLMUsage getUsage();
}