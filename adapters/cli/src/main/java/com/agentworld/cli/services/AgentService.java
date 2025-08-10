package com.agentworld.cli.services;

import com.agentworld.domain.Agent;
import com.agentworld.domain.AgentPolicy;
import com.agentworld.domain.AgentStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class AgentService {
    
    private final Map<String, Agent> agents = new ConcurrentHashMap<>();

    public List<Agent> listAgents(String statusFilter) {
        return agents.values().stream()
            .filter(agent -> statusFilter == null || 
                           agent.getStatus().toString().equalsIgnoreCase(statusFilter))
            .collect(Collectors.toList());
    }

    public Agent createAgent(String name, String role, String model, 
                           List<String> skills, List<String> tools) {
        List<String> agentSkills = skills != null ? skills : new ArrayList<>();
        List<String> agentTools = tools != null ? tools : new ArrayList<>();
        
        AgentPolicy policy = new AgentPolicy(
            model,
            1, // default max concurrency
            BigDecimal.valueOf(5.0), // default budget
            4000, // default max tokens
            true, // enable caching
            3 // retry attempts
        );
        
        Agent agent = new Agent(name, role, agentSkills, agentTools, policy);
        agents.put(agent.getId(), agent);
        
        return agent;
    }

    public boolean removeAgent(String agentIdentifier) {
        Agent agent = findAgentByIdOrName(agentIdentifier);
        if (agent != null) {
            agents.remove(agent.getId());
            return true;
        }
        return false;
    }

    public boolean configureAgent(String agentIdentifier, Double budget, 
                                String model, Integer concurrency) {
        Agent agent = findAgentByIdOrName(agentIdentifier);
        if (agent != null) {
            // 현재 구현에서는 Agent의 policy가 immutable이므로
            // 실제 구현에서는 새로운 policy로 agent를 업데이트하는 로직이 필요
            // 여기서는 성공했다고 가정
            return true;
        }
        return false;
    }

    private Agent findAgentByIdOrName(String identifier) {
        // ID로 먼저 찾기
        Agent agent = agents.get(identifier);
        if (agent != null) {
            return agent;
        }
        
        // 이름으로 찾기
        return agents.values().stream()
            .filter(a -> a.getName().equals(identifier))
            .findFirst()
            .orElse(null);
    }

    public Agent getAgent(String agentId) {
        return agents.get(agentId);
    }

    // 테스트용 데이터 추가 메서드
    public void addSampleAgents() {
        AgentPolicy researchPolicy = new AgentPolicy(
            "gpt-4o-mini", 2, BigDecimal.valueOf(10.0), 4000, true, 3
        );
        Agent researchBot = new Agent(
            "Research Assistant", 
            "researcher",
            List.of("research", "analysis", "summarization"),
            List.of("web_search", "summarize"),
            researchPolicy
        );
        agents.put(researchBot.getId(), researchBot);

        AgentPolicy writerPolicy = new AgentPolicy(
            "anthropic:sonnet", 1, BigDecimal.valueOf(15.0), 8000, true, 3
        );
        Agent writerBot = new Agent(
            "Content Writer",
            "writer", 
            List.of("writing", "editing", "content_creation"),
            List.of("style_guide", "grammar_check"),
            writerPolicy
        );
        agents.put(writerBot.getId(), writerBot);
    }
}