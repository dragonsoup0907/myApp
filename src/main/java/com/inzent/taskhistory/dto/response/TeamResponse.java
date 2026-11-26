package com.inzent.taskhistory.dto.response;

import com.inzent.taskhistory.domain.Team;

public record TeamResponse(String code, String name) {

    public static TeamResponse from(Team team) {
        return new TeamResponse(team.name(), team.getDisplayName());
    }
}