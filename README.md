# AgentWorld Chain 🔗

> LangChain처럼 설정 파일 기반으로 에이전트 체인을 구성하고, 실행 과정을 시각화하는 오케스트레이션 시스템

[![Java](https://img.shields.io/badge/Java-17%2B-orange)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.0-green)](https://spring.io/projects/spring-boot)
[![License](https://img.shields.io/badge/License-MIT-blue)](LICENSE)

## 🌟 주요 기능

### 📊 시각화 다이어그램
- **Plan Diagram**: 실행 전 체인 구조를 시각화 (계획)
- **Running Diagram**: 실제 실행 과정을 실시간으로 시각화 (Request/Response 포함)
- **Execution Summary**: 실행 완료 후 상세 통계 제공

### 🎯 고급 흐름 제어
- **🔄 Loop**: 설정 가능한 반복 횟수로 단계 반복
- **❓ Condition**: 동적 조건에 따른 분기 실행
- **⚡ Parallel**: 여러 단계를 동시에 병렬 실행
- **🔗 Dependencies**: 입출력 의존성으로 단계 연결

### 🤖 멀티 에이전트 협업
- **Architect** (🏗️): 시스템 설계 및 아키텍처
- **Developer** (💻): 코드 구현
- **Reviewer** (👁️): 코드 리뷰 및 품질 검사
- **Analyzer** (🔍): 보안 및 성능 분석
- **Tester** (🧪): 테스트 생성 및 검증
- **Documenter** (📝): 문서화 작성

## 📸 실행 예시

### Plan Diagram (실행 전 계획)
```
╔════════════════════════════════════════════════════════════════╗
║  체인: 데모 시각화 체인                                       ║
╚════════════════════════════════════════════════════════════════╝

┌─────────┐
│  시작   │
└────┬────┘
     │
┌────▼────────────────────────┐
│ 🏗️ 초기_설계 [설계자]        │
└─────────────────────────────┘
     │
┌────▼────────────────────────┐
│ 🔄 반복: 구현_루프          │
│   반복횟수: 2              │
└────┬────────────────────────┘
     │
     ├─╮ [반복 본문]
     └─╯ [반복 종료]
     │
┌────▼────────────────────────┐
│ ⚡ 병렬: 검토               │
└────┬────────────────────────┘
     │
┌────▼────┐
│  종료   │
└─────────┘
```

### Running Diagram (실행 중 과정)
```
╔════════════════════════════════════════════════════════════════╗
║           실행 흐름: 데모 시각화 체인                         ║
╚════════════════════════════════════════════════════════════════╝

18:11:51.133 ├──▶ 🏗️ [실행중] 초기_설계 단계 시작
         │   ➤ 요청: 
         │   ┌────────────────────────────────────┐
         │   │ REST API를 설계하세요              │
         │   └────────────────────────────────────┘
         │   ◀ 응답: 
         │   ┌────────────────────────────────────┐
         │   │ 1. GET /todos - 모든 할일 조회     │
         │   │ 2. POST /todos - 새 할일 생성      │
         │   └────────────────────────────────────┘
         ├──✓ 초기_설계 완료 (207ms)
```

## 🚀 빠른 시작

### 사전 요구사항
- Java 17+
- Maven 3.6+
- Claude CLI (선택사항, 실제 LLM 실행용)

### 설치

1. 레포지토리 클론:
```bash
git clone https://github.com/devload/agentworld-chain.git
cd agentworld-chain
```

2. 프로젝트 빌드:
```bash
mvn clean package -DskipTests
```

3. 첫 체인 실행:
```bash
# 체인 구조 확인 (Plan Diagram)
java -jar adapters/cli/target/agentworld-cli-1.0.0.jar chain visualize chains/demo-chain.yaml

# 시각화와 함께 실행 (Running Diagram)
java -jar adapters/cli/target/agentworld-cli-1.0.0.jar chain execute chains/demo-chain.yaml
```

## 📖 사용법

### 체인 설정 파일 작성 (YAML)

```yaml
name: "내 체인"
description: "체인 설명"
context:
  project: "MyProject"

steps:
  - id: "design"
    type: "agent"
    agent: "architect"
    prompt: "간단한 REST API를 설계하세요"
    
  - id: "implement_loop"
    type: "loop"
    iterations: 2
    loopSteps:
      - id: "implement_${loop_iteration}"
        type: "agent"
        agent: "developer"
        inputFrom: "design"
        prompt: "엔드포인트 ${loop_iteration} 구현"
        
  - id: "review"
    type: "parallel"
    parallelSteps:
      - id: "code_review"
        type: "agent"
        agent: "reviewer"
        prompt: "코드 품질 검토"
      - id: "security_check"
        type: "agent"
        agent: "analyzer"
        prompt: "보안 검사"
```

### 사용 가능한 명령어

```bash
# Plan Diagram 보기 (실행하지 않고 계획만 확인)
java -jar agentworld-cli.jar chain visualize <chain.yaml>

# Running Diagram과 함께 실행 (실시간 시각화)
java -jar agentworld-cli.jar chain execute <chain.yaml>

# 실행 로그 저장
java -jar agentworld-cli.jar chain execute <chain.yaml> -s execution.log

# 시각화 없이 실행
java -jar agentworld-cli.jar chain custom <chain.yaml>
```

### 명령어 옵션

| 명령어 | 설명 | 옵션 |
|--------|------|------|
| `visualize` | 실행 없이 체인 구조만 표시 | - |
| `execute` | 실시간 시각화와 함께 실행 | `-s`: 로그 저장<br>`--no-flow`: 흐름 숨기기<br>`--no-summary`: 요약 숨기기 |
| `custom` | 기본 출력으로 실행 | `-v`: 시각화 활성화 |

## 🏗️ 아키텍처

### Hexagonal Architecture
```
┌─────────────────────────────────────────┐
│            Application Core             │
│  ┌────────────────────────────────┐    │
│  │   Domain (Agents, Chains)      │    │
│  └────────────────────────────────┘    │
│  ┌────────────────────────────────┐    │
│  │   Application Services         │    │
│  │  (ChainExecutor, Visualizer)   │    │
│  └────────────────────────────────┘    │
└─────────────────────────────────────────┘
           ▲                    ▲
           │                    │
    ┌──────┴──────┐      ┌─────┴──────┐
    │   Adapters  │      │   Ports    │
    │  (CLI, LLM) │      │ (Storage)  │
    └─────────────┘      └────────────┘
```

### 프로젝트 구조
```
agentworld/
├── core/                      # 도메인 및 애플리케이션 로직
│   ├── domain/               # 엔티티 (Agent, Skill, Task)
│   └── application/          # 서비스 및 유스케이스
├── adapters/
│   ├── cli/                  # 명령줄 인터페이스
│   ├── llm/                  # LLM 통합
│   └── storage/              # 데이터 영속성
└── chains/                   # 체인 설정 파일
    ├── demo-chain.yaml
    ├── simple-test-chain.yaml
    └── project-development-chain.yaml
```

## 🎨 시각화 기능

### Plan Diagram 요소
- **🏗️ Architect**: 시스템 설계 단계
- **💻 Developer**: 구현 단계
- **🔄 Loop**: 설정 가능한 반복
- **⚡ Parallel**: 동시 실행
- **❓ Condition**: 분기 로직
- **→ Dependencies**: 입출력 흐름

### Running Diagram 기능
- **타임스탬프**: 정확한 실행 시간
- **Request/Response**: 실제 주고받은 메시지
- **상태 표시**: ✅ 성공, ❌ 실패, 🔄 실행중
- **실행 시간 추적**: 각 단계별 성능 측정
- **병렬 시각화**: Fork와 Join 지점 표시

## 🔧 설정

### 체인 설정 구조

```yaml
name: "체인 이름"
description: "체인 설명"
context:                      # 전역 변수
  key: value

steps:
  - id: "step_id"
    type: "agent|loop|condition|parallel"
    agent: "architect|developer|reviewer|analyzer|tester|documenter"
    prompt: "작업 설명"
    inputFrom: "previous_step_id"
    
  # Loop 설정
  - id: "loop_id"
    type: "loop"
    iterations: 3
    until: "condition"
    loopSteps: [...]
    
  # Condition 설정
  - id: "condition_id"
    type: "condition"
    condition: "expression"
    thenSteps: [...]
    elseSteps: [...]
    
  # Parallel 설정
  - id: "parallel_id"
    type: "parallel"
    mergeStrategy: "concat|first|last"
    parallelSteps: [...]
```

## 📚 예제

### 간단한 코드 리뷰 체인
```yaml
name: "코드 리뷰"
steps:
  - id: "review"
    type: "agent"
    agent: "reviewer"
    prompt: "이 코드의 품질을 검토하세요"
```

### 복잡한 개발 체인
```yaml
name: "전체 개발"
steps:
  - id: "design"
    type: "agent"
    agent: "architect"
    prompt: "시스템을 설계하세요"
    
  - id: "development"
    type: "loop"
    iterations: 3
    loopSteps:
      - id: "implement"
        type: "agent"
        agent: "developer"
        prompt: "기능 ${loop_iteration} 구현"
        
  - id: "testing"
    type: "parallel"
    parallelSteps:
      - id: "unit_test"
        type: "agent"
        agent: "tester"
        prompt: "단위 테스트 작성"
      - id: "integration_test"
        type: "agent"
        agent: "tester"
        prompt: "통합 테스트 작성"
```

## 🎯 주요 특징

### LangChain과의 차이점
- **시각적 디버깅**: Plan/Running Diagram으로 실행 과정을 직관적으로 파악
- **한글 지원**: 모든 메시지와 프롬프트에서 한글 완벽 지원
- **간단한 YAML 설정**: 복잡한 코드 없이 YAML로 체인 구성
- **실시간 모니터링**: Request/Response를 실시간으로 확인

### 핵심 컴포넌트
- **ChainExecutor**: 체인 실행 엔진
- **ExecutionVisualizer**: 실행 과정 시각화
- **ChainConfig**: YAML/JSON 파서
- **AdvancedChainExecutor**: Loop/Condition/Parallel 지원

## 🤝 기여하기

기여를 환영합니다! Pull Request를 보내주세요.

1. 레포지토리 Fork
2. 기능 브랜치 생성 (`git checkout -b feature/AmazingFeature`)
3. 변경사항 커밋 (`git commit -m 'Add some AmazingFeature'`)
4. 브랜치에 푸시 (`git push origin feature/AmazingFeature`)
5. Pull Request 열기

## 📝 라이센스

이 프로젝트는 MIT 라이센스 하에 있습니다 - 자세한 내용은 [LICENSE](LICENSE) 파일을 참고하세요.

## 🙏 감사의 말

- [LangChain](https://github.com/langchain-ai/langchain)에서 영감을 받았습니다
- Spring Boot와 Java로 구축되었습니다
- LLM 통합을 위해 Claude CLI를 사용합니다

## 📧 연락처

- GitHub: [@devload](https://github.com/devload)
- 프로젝트 링크: [https://github.com/devload/agentworld-chain](https://github.com/devload/agentworld-chain)

---

**Claude CLI 통합으로 만들어진 프로젝트입니다 ❤️**