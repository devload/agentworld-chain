package com.agentworld.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class MessageTest {

    private Message message;
    private CostInfo costInfo;

    @BeforeEach
    void setUp() {
        costInfo = new CostInfo(
            BigDecimal.valueOf(0.01),
            BigDecimal.valueOf(0.005),
            500L,
            150,
            "USD"
        );
        
        message = new Message(
            "agent-123",
            "agent-456", 
            MessageChannel.DIRECT,
            MessageKind.TEXT,
            "Hello, how can I help you?",
            costInfo
        );
    }

    @Test
    @DisplayName("Message 생성 시 기본값이 올바르게 설정되어야 한다")
    void testMessageCreation() {
        assertNotNull(message.getId());
        assertEquals("agent-123", message.getFromId());
        assertEquals("agent-456", message.getToId());
        assertEquals(MessageChannel.DIRECT, message.getChannel());
        assertEquals(MessageKind.TEXT, message.getKind());
        assertEquals("Hello, how can I help you?", message.getPayload());
        assertEquals(costInfo, message.getCost());
        assertNotNull(message.getTimestamp());
        assertNotNull(message.getCorrelationId());
        assertEquals(MessageStatus.PENDING, message.getStatus());
        assertTrue(message.getTags().isEmpty());
    }

    @Test
    @DisplayName("Message 전달 시 상태가 DELIVERED로 변경되어야 한다")
    void testDeliverMessage() {
        message.deliver();
        assertEquals(MessageStatus.DELIVERED, message.getStatus());
    }

    @Test
    @DisplayName("Message 실패 시 상태가 FAILED로 변경되어야 한다")
    void testFailMessage() {
        message.fail();
        assertEquals(MessageStatus.FAILED, message.getStatus());
    }

    @Test
    @DisplayName("Message에 태그를 추가할 수 있어야 한다")
    void testAddTag() {
        message.addTag("priority", "high");
        message.addTag("category", "support");
        
        assertEquals("high", message.getTags().get("priority"));
        assertEquals("support", message.getTags().get("category"));
        assertEquals(2, message.getTags().size());
    }

    @Test
    @DisplayName("correlationId를 지정하여 Message를 생성할 수 있어야 한다")
    void testMessageWithCorrelationId() {
        String customCorrelationId = "custom-correlation-123";
        Message messageWithCorrelation = new Message(
            "agent-789",
            "agent-101",
            MessageChannel.TEAM,
            MessageKind.TOOL_CALL,
            "execute search",
            costInfo,
            customCorrelationId
        );
        
        assertEquals(customCorrelationId, messageWithCorrelation.getCorrelationId());
    }

    @Test
    @DisplayName("CostInfo zero 메서드가 올바르게 동작해야 한다")
    void testCostInfoZero() {
        CostInfo zeroCost = CostInfo.zero();
        
        assertEquals(BigDecimal.ZERO, zeroCost.modelCost());
        assertEquals(BigDecimal.ZERO, zeroCost.toolCost());
        assertEquals(0L, zeroCost.processingTimeMs());
        assertEquals(0, zeroCost.tokensUsed());
        assertEquals("USD", zeroCost.currency());
        assertEquals(BigDecimal.ZERO, zeroCost.getTotalCost());
    }

    @Test
    @DisplayName("CostInfo getTotalCost가 올바르게 계산되어야 한다")
    void testCostInfoTotalCost() {
        BigDecimal expectedTotal = BigDecimal.valueOf(0.01).add(BigDecimal.valueOf(0.005));
        assertEquals(expectedTotal, costInfo.getTotalCost());
    }

    @Test
    @DisplayName("다양한 MessageChannel 타입을 사용할 수 있어야 한다")
    void testDifferentMessageChannels() {
        Message systemMessage = new Message("system", "agent-123", MessageChannel.SYSTEM, 
                                          MessageKind.SYSTEM_NOTIFICATION, "System alert", CostInfo.zero());
        Message teamMessage = new Message("agent-123", "team-research", MessageChannel.TEAM,
                                        MessageKind.TEXT, "Team update", CostInfo.zero());
        Message broadcastMessage = new Message("admin", "all", MessageChannel.BROADCAST,
                                             MessageKind.EVENT, "Maintenance notice", CostInfo.zero());
        
        assertEquals(MessageChannel.SYSTEM, systemMessage.getChannel());
        assertEquals(MessageChannel.TEAM, teamMessage.getChannel());
        assertEquals(MessageChannel.BROADCAST, broadcastMessage.getChannel());
    }

    @Test
    @DisplayName("다양한 MessageKind 타입을 사용할 수 있어야 한다")
    void testDifferentMessageKinds() {
        Message textMessage = new Message("agent-1", "agent-2", MessageChannel.DIRECT,
                                        MessageKind.TEXT, "Hello", CostInfo.zero());
        Message toolCallMessage = new Message("agent-1", "agent-2", MessageChannel.DIRECT,
                                            MessageKind.TOOL_CALL, "search(query)", CostInfo.zero());
        Message toolResultMessage = new Message("agent-1", "agent-2", MessageChannel.DIRECT,
                                               MessageKind.TOOL_RESULT, "Search results: ...", CostInfo.zero());
        Message errorMessage = new Message("agent-1", "agent-2", MessageChannel.DIRECT,
                                         MessageKind.ERROR, "Connection failed", CostInfo.zero());
        
        assertEquals(MessageKind.TEXT, textMessage.getKind());
        assertEquals(MessageKind.TOOL_CALL, toolCallMessage.getKind());
        assertEquals(MessageKind.TOOL_RESULT, toolResultMessage.getKind());
        assertEquals(MessageKind.ERROR, errorMessage.getKind());
    }

    @Test
    @DisplayName("toString 메서드가 올바른 형식을 반환해야 한다")
    void testToString() {
        String toString = message.toString();
        
        assertTrue(toString.contains(message.getId()));
        assertTrue(toString.contains("agent-123"));
        assertTrue(toString.contains("agent-456"));
        assertTrue(toString.contains("TEXT"));
        assertTrue(toString.contains("PENDING"));
    }
}