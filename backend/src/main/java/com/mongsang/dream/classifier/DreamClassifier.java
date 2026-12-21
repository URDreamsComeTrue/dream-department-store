package com.mongsang.dream.classifier;

/**
 * 꿈 이야기를 길몽/잔잔한 꿈/흉몽으로 분류하고 풀이를 만드는 AI를 감싼다.
 *
 * <p>Service는 이 인터페이스만 알고, 어떤 AI를 어떻게 부르는지는 모른다. 그래서 테스트에서는 가짜 구현을 넣어 AI 키 없이
 * 돌릴 수 있고, AI 제공자를 바꿔도 구현 클래스 하나만 바꾸면 된다.
 */
public interface DreamClassifier {

    /**
     * 꿈을 분류한다. 여러 요청이 동시에 불러도 안전해야 한다(구현은 상태를 갖지 않는다).
     *
     * @param content 꿈 이야기 (검증을 마친 값)
     * @return 분류 결과. 항상 규칙에 맞는 값만 돌려준다
     * @throws DreamClassifierException AI 호출 실패, 시간 초과, 규칙에 맞지 않는 응답
     */
    DreamClassification classify(String content);
}
