package com.inzent.taskhistory.domain;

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
}