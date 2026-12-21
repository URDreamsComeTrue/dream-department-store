package com.mongsang.dream.domain;

/** 보관한 꿈의 상태. */
public enum DreamStatus {
    /** 보관 중: 내 보관함에만 있다. 수정, 삭제할 수 있다 */
    KEPT,
    /** 진열 중: 방울로 봉인되어 진열장에 올라가 있다 */
    SEALED,
    /** 데려감: 다른 회원이 데려갔다 */
    GIVEN
}
