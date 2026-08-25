package com.example.memo.domain.model.vo

/**
 * 메모 카드의 배경색을 나타내는 Value Object(값 객체).
 *
 * ─── 왜 String 대신 enum을 쓰나? ────────────────────────────────────────────
 * 색상은 무한히 많은 문자열 중 하나가 아니라, 정해진 팔레트 중 하나다.
 * enum으로 정의하면:
 *   1. 허용되는 색상 목록이 코드에 명시된다 → 가독성 향상
 *   2. "#gg0000" 같은 잘못된 색상 코드가 도메인에 들어오는 것을 차단한다
 *   3. when 구문에서 모든 경우를 빠짐없이 처리했는지 컴파일러가 검사한다
 *
 * ─── enum이 Value Object인 이유 ─────────────────────────────────────────────
 * MemoColor.YELLOW == MemoColor.YELLOW 는 항상 true다.
 * 식별자 없이 값 자체로 동등성을 판단하므로 Value Object의 요건을 만족한다.
 *
 * ─── Google Keep의 색상 팔레트와 동일 ─────────────────────────────────────
 * 각 hex 값은 Google Keep 앱에서 실제로 사용하는 색상 코드다.
 */
enum class MemoColor(
    /** 이 색상을 HTML/CSS에서 사용할 수 있는 16진수 색상 코드 */
    val hex: String
) {
    DEFAULT("#ffffff"),    // 흰색 (기본값)
    RED("#f28b82"),        // 빨강
    ORANGE("#fbbc04"),     // 주황
    YELLOW("#fff475"),     // 노랑
    GREEN("#ccff90"),      // 초록
    TEAL("#a7ffeb"),       // 청록
    BLUE("#cbf0f8"),       // 하늘
    DARK_BLUE("#aecbfa"),  // 파랑
    PURPLE("#d7aefb"),     // 보라
    PINK("#fdcfe8"),       // 분홍
    BROWN("#e6c9a8"),      // 갈색
    GRAY("#e8eaed");       // 회색

    companion object {
        /**
         * hex 문자열을 MemoColor enum으로 변환한다.
         *
         * 외부(HTTP 요청, DB)에서 문자열로 들어온 색상 코드를 도메인 타입으로 변환할 때 사용한다.
         *
         * ─── 안전한 변환 전략 ────────────────────────────────────────────────
         * 알 수 없는 색상 코드가 들어왔을 때 예외를 던지지 않고 DEFAULT를 반환한다.
         * 이렇게 하면 사용자가 이상한 색상 코드를 보내도 서버가 죽지 않는다.
         * (엄격하게 예외를 던질 수도 있지만, 이 도메인에서는 관대한 처리가 더 자연스럽다.)
         *
         * equalsIgnoreCase를 사용하는 이유: "#FFFFFF"와 "#ffffff"를 동일하게 처리하기 위해.
         *
         * @param hex "#ffffff" 형태의 16진수 색상 코드
         * @return 해당하는 MemoColor, 없으면 DEFAULT
         */
        fun fromHex(hex: String): MemoColor =
            entries.find { it.hex.equals(hex, ignoreCase = true) } ?: DEFAULT
    }
}
