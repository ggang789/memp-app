package com.example.memo.application.service

import com.example.memo.application.port.`in`.label.*
import com.example.memo.application.port.out.label.LoadLabelPort
import com.example.memo.application.port.out.label.SaveLabelPort
import com.example.memo.domain.exception.LabelNotFoundException
import com.example.memo.domain.model.Label
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 라벨 관련 유스케이스를 구현하는 애플리케이션 서비스.
 *
 * ─── 이 클래스의 역할 ─────────────────────────────────────────────────────────
 * 1. 여러 Inbound Port(UseCase 인터페이스)를 한 클래스에서 구현한다.
 * 2. Outbound Port(LoadLabelPort, SaveLabelPort)를 통해 DB와 간접 통신한다.
 * 3. 트랜잭션 경계를 설정한다.
 *
 * ─── @Service 어노테이션 ─────────────────────────────────────────────────────
 * @Service는 @Component의 특수화 버전이다.
 * Spring이 이 클래스를 Bean으로 등록해 DI(의존성 주입) 컨테이너에서 관리하게 한다.
 * @Component와 기능은 동일하지만, "이 클래스는 서비스 레이어"라는 의미를 명확히 한다.
 *
 * ─── @Transactional 어노테이션 ───────────────────────────────────────────────
 * 클래스 레벨에 @Transactional을 붙이면 모든 public 메서드가 트랜잭션 안에서 실행된다.
 *
 * 트랜잭션이란? DB 작업의 논리적 단위. 모두 성공(commit)하거나 모두 실패(rollback)한다.
 *   예: 라벨 저장 중 에러 → 데이터가 중간에 저장된 채로 남지 않음
 *
 * ─── 여러 UseCase 인터페이스를 한 서비스가 구현하는 이유 ──────────────────────
 * Create/Update/Delete/Get은 모두 라벨 도메인의 작업이므로 하나의 서비스로 응집한다.
 * 인터페이스를 분리하되 구현은 하나에 모으는 것이 실용적인 균형점이다.
 */
@Service
@Transactional
class LabelService(
    // 생성자 주입(Constructor Injection): Spring이 해당 인터페이스를 구현한 Bean을
    // 자동으로 찾아 주입한다 (LabelRepositoryAdapter가 주입됨)
    private val loadLabelPort: LoadLabelPort,
    private val saveLabelPort: SaveLabelPort,
) : CreateLabelUseCase, UpdateLabelUseCase, DeleteLabelUseCase, GetLabelUseCase {

    /**
     * 새 라벨을 생성한다.
     *
     * 처리 순서:
     *   1. 동일한 이름의 라벨이 있는지 확인 (중복 방지)
     *   2. 도메인 팩토리 메서드로 라벨 객체 생성
     *   3. 포트를 통해 저장
     */
    override fun create(command: CreateLabelUseCase.Command): Label {
        // 이름 중복 검사: 동일한 이름의 라벨이 존재하면 예외를 던진다
        // require()는 조건이 false일 때 IllegalArgumentException을 발생시킨다
        require(!loadLabelPort.existsByName(command.name)) {
            "Label '${command.name}' already exists"
        }

        // Label.create(): 도메인 팩토리 메서드로 유효성 검증 후 객체 생성
        val label = Label.create(command.name)

        // saveLabelPort.save(): Outbound Port를 통해 DB에 저장
        // 저장 후 DB가 부여한 id가 포함된 새 Label 객체를 반환
        return saveLabelPort.save(label)
    }

    /**
     * 라벨 이름을 수정한다.
     *
     * 처리 순서:
     *   1. 해당 ID의 라벨 조회 (없으면 예외)
     *   2. 도메인 메서드로 이름 변경 (비즈니스 규칙 적용)
     *   3. 포트를 통해 저장
     */
    override fun update(command: UpdateLabelUseCase.Command): Label {
        // findById()가 null을 반환하면 엘비스 연산자(?:)로 예외를 던진다
        // 엘비스 연산자: null이면 우측 표현식을 실행한다
        val label = loadLabelPort.findById(command.id)
            ?: throw LabelNotFoundException(command.id)

        // label.rename(): 도메인 메서드 호출 — 유효성 검증 + 이름 변경
        // 서비스에서 label.name = command.name 처럼 직접 수정하지 않는다
        label.rename(command.name)

        return saveLabelPort.save(label)
    }

    /**
     * 라벨을 삭제한다.
     *
     * 삭제 전 존재 여부를 확인해 명확한 에러 메시지를 제공한다.
     * (존재하지 않는 ID 삭제 시 Spring Data JPA는 예외를 던지지 않아 사용자가 혼란스러울 수 있다)
     */
    override fun delete(id: Long) {
        loadLabelPort.findById(id) ?: throw LabelNotFoundException(id)
        saveLabelPort.delete(id)
    }

    /**
     * ID로 라벨을 조회한다.
     *
     * @Transactional(readOnly = true):
     *   읽기 전용 트랜잭션을 설정한다.
     *   JPA의 더티 체킹(Dirty Checking)을 비활성화해 성능을 높인다.
     *   DB 레플리카(읽기 전용 복제 서버)가 있다면 자동으로 거기서 조회한다.
     *
     * 클래스 레벨의 @Transactional보다 메서드 레벨 설정이 우선순위가 높다.
     */
    @Transactional(readOnly = true)
    override fun getById(id: Long): Label =
        loadLabelPort.findById(id) ?: throw LabelNotFoundException(id)

    /**
     * 모든 라벨을 조회한다.
     */
    @Transactional(readOnly = true)
    override fun getAll(): List<Label> = loadLabelPort.findAll()
}
