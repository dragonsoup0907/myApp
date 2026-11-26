package com.inzent.taskhistory.domain;

import com.inzent.taskhistory.common.BusinessException;
import com.inzent.taskhistory.common.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Team {

    ECM1("ECM1팀"),
    ECM2("ECM2팀"),
    DB1("DB1팀"),
    DB2("DB2팀"),
    EDM("EDM팀"),
    PPR("PPR팀"),
    BD1("기술2본부 BD1팀"),
    BD2("기술2본부 BD2팀");

    private final String displayName;

    // 팀 코드 문자열을 Team으로 바꾼다. 없는 코드면 INVALID_TEAM
    public static Team from(String code) {
        try {
            return Team.valueOf(code);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.INVALID_TEAM);
        }
    }
}