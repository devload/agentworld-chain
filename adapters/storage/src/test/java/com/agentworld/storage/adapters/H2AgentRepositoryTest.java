package com.agentworld.storage.adapters;

import com.agentworld.domain.Agent;
import com.agentworld.domain.AgentPolicy;
import com.agentworld.domain.AgentStatus;
import com.agentworld.storage.repositories.JpaAgentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@Import(H2AgentRepository.class)
class H2AgentRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;
    
    @Autowired
    private H2AgentRepository agentRepository;
    
    @Autowired
    private JpaAgentRepository jpaRepository;
    
    private Agent testAgent;
    private AgentPolicy testPolicy;

    @BeforeEach
    void setUp() {
        testPolicy = new AgentPolicy(
            "gpt-4o-mini",
            2,
            BigDecimal.valueOf(10.0),
            4000,
            true,
            3
        );
        
        testAgent = new Agent(
            "TestBot",
            "tester",
            Arrays.asList("testing", "analysis"),
            Arrays.asList("junit", "mockito"),
            testPolicy
        );
    }

    @Test
    @DisplayName("Agent 저장이 올바르게 동작해야 한다")
    void testSave() {
        Agent saved = agentRepository.save(testAgent);
        
        assertNotNull(saved.getId());
        assertEquals("TestBot", saved.getName());
        assertEquals("tester", saved.getRole());
        assertEquals(Arrays.asList("testing", "analysis"), saved.getSkills());
        assertEquals(Arrays.asList("junit", "mockito"), saved.getTools());
        assertEquals(testPolicy, saved.getPolicy());
        assertEquals(AgentStatus.IDLE, saved.getStatus());
    }

    @Test
    @DisplayName("ID로 Agent 조회가 올바르게 동작해야 한다")
    void testFindById() {
        Agent saved = agentRepository.save(testAgent);
        
        Optional<Agent> found = agentRepository.findById(saved.getId());
        
        assertTrue(found.isPresent());
        assertEquals(saved.getId(), found.get().getId());
        assertEquals("TestBot", found.get().getName());
    }

    @Test
    @DisplayName("존재하지 않는 ID로 조회 시 Empty를 반환해야 한다")
    void testFindByIdNotFound() {
        Optional<Agent> found = agentRepository.findById("nonexistent-id");
        
        assertFalse(found.isPresent());
    }

    @Test
    @DisplayName("이름으로 Agent 조회가 올바르게 동작해야 한다")
    void testFindByName() {
        agentRepository.save(testAgent);
        
        Optional<Agent> found = agentRepository.findByName("TestBot");
        
        assertTrue(found.isPresent());
        assertEquals("TestBot", found.get().getName());
        assertEquals("tester", found.get().getRole());
    }

    @Test
    @DisplayName("상태별 Agent 조회가 올바르게 동작해야 한다")
    void testFindByStatus() {
        Agent agent1 = agentRepository.save(testAgent);
        
        Agent agent2 = new Agent("BusyBot", "worker", 
                                Arrays.asList("work"), Arrays.asList("tool"), testPolicy);
        agent2.updateStatus(AgentStatus.BUSY);
        agentRepository.save(agent2);
        
        List<Agent> idleAgents = agentRepository.findByStatus(AgentStatus.IDLE);
        List<Agent> busyAgents = agentRepository.findByStatus(AgentStatus.BUSY);
        
        assertEquals(1, idleAgents.size());
        assertEquals(1, busyAgents.size());
        assertEquals("TestBot", idleAgents.get(0).getName());
        assertEquals("BusyBot", busyAgents.get(0).getName());
    }

    @Test
    @DisplayName("역할별 Agent 조회가 올바르게 동작해야 한다")
    void testFindByRole() {
        agentRepository.save(testAgent);
        
        Agent researcher = new Agent("ResearchBot", "researcher",
                                   Arrays.asList("research"), Arrays.asList("search"), testPolicy);
        agentRepository.save(researcher);
        
        List<Agent> testers = agentRepository.findByRole("tester");
        List<Agent> researchers = agentRepository.findByRole("researcher");
        
        assertEquals(1, testers.size());
        assertEquals(1, researchers.size());
        assertEquals("TestBot", testers.get(0).getName());
        assertEquals("ResearchBot", researchers.get(0).getName());
    }

    @Test
    @DisplayName("모든 Agent 조회가 올바르게 동작해야 한다")
    void testFindAll() {
        agentRepository.save(testAgent);
        
        Agent another = new Agent("AnotherBot", "assistant",
                                 Arrays.asList("help"), Arrays.asList("chat"), testPolicy);
        agentRepository.save(another);
        
        List<Agent> all = agentRepository.findAll();
        
        assertEquals(2, all.size());
    }

    @Test
    @DisplayName("Agent 삭제가 올바르게 동작해야 한다")
    void testDeleteById() {
        Agent saved = agentRepository.save(testAgent);
        
        boolean deleted = agentRepository.deleteById(saved.getId());
        
        assertTrue(deleted);
        assertFalse(agentRepository.findById(saved.getId()).isPresent());
    }

    @Test
    @DisplayName("존재하지 않는 Agent 삭제 시 false를 반환해야 한다")
    void testDeleteByIdNotFound() {
        boolean deleted = agentRepository.deleteById("nonexistent-id");
        
        assertFalse(deleted);
    }

    @Test
    @DisplayName("Agent 개수 조회가 올바르게 동작해야 한다")
    void testCount() {
        assertEquals(0, agentRepository.count());
        
        agentRepository.save(testAgent);
        assertEquals(1, agentRepository.count());
        
        Agent another = new Agent("AnotherBot", "assistant",
                                 Arrays.asList("help"), Arrays.asList("chat"), testPolicy);
        agentRepository.save(another);
        assertEquals(2, agentRepository.count());
    }

    @Test
    @DisplayName("Agent 메모리 업데이트 후 저장이 올바르게 동작해야 한다")
    void testSaveWithMemory() {
        testAgent.updateMemory("current_task", "testing-123");
        testAgent.updateMemory("progress", 0.75);
        
        Agent saved = agentRepository.save(testAgent);
        
        Optional<Agent> retrieved = agentRepository.findById(saved.getId());
        assertTrue(retrieved.isPresent());
        
        Agent found = retrieved.get();
        assertEquals("testing-123", found.getMemory().get("current_task"));
        assertEquals(0.75, found.getMemory().get("progress"));
    }
}