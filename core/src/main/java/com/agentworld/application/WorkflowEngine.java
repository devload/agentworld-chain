package com.agentworld.application;

import com.agentworld.domain.Run;
import com.agentworld.domain.Task;

import java.util.concurrent.CompletableFuture;

public interface WorkflowEngine {
    
    /**
     * 새로운 워크플로우 실행을 시작합니다.
     */
    CompletableFuture<Run> startWorkflow(Task task);
    
    /**
     * 기존 실행을 일시정지합니다.
     */
    CompletableFuture<Void> pauseRun(String runId);
    
    /**
     * 일시정지된 실행을 재개합니다.
     */
    CompletableFuture<Void> resumeRun(String runId);
    
    /**
     * 실행을 취소합니다.
     */
    CompletableFuture<Void> cancelRun(String runId);
    
    /**
     * 실행 상태를 조회합니다.
     */
    Run getRunStatus(String runId);
    
    /**
     * 워크플로우 엔진을 종료합니다.
     */
    void shutdown();
}