package com.example.memo

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

/**
 * 애플리케이션의 진입점(Entry Point) 클래스.
 *
 * @SpringBootApplication 은 세 가지 어노테이션을 합친 편의 어노테이션이다.
 *   - @Configuration      : 이 클래스가 Spring Bean 설정 클래스임을 선언
 *   - @EnableAutoConfiguration : classpath에 있는 라이브러리를 보고 Spring이 자동으로 Bean을 등록
 *   - @ComponentScan      : 현재 패키지(com.example.memo) 하위의 @Component, @Service,
 *                           @Repository, @Controller 등을 자동으로 스캔해 Bean으로 등록
 *
 * 헥사고날 아키텍처에서 이 클래스는 어떤 레이어에도 속하지 않는다.
 * 단순히 Spring Boot를 시작시키는 진입점 역할만 한다.
 */
@SpringBootApplication
class MemoApplication

/**
 * JVM이 가장 먼저 호출하는 main 함수.
 *
 * runApplication<MemoApplication>(*args) 는 Spring Boot 애플리케이션을 실행한다.
 *   - 내장 Tomcat 서버를 시작하고 8080 포트를 열어 HTTP 요청을 받을 준비를 한다.
 *   - H2 인메모리 데이터베이스를 초기화하고 JPA 엔티티 테이블을 생성한다.
 *   - *args 는 커맨드라인 인수를 Spring에 전달한다 (예: --server.port=9090).
 */
fun main(args: Array<String>) {
    runApplication<MemoApplication>(*args)
}
