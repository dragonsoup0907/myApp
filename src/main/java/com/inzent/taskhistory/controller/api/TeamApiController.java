package com.inzent.taskhistory.controller.api;

import com.inzent.taskhistory.domain.Team;
import com.inzent.taskhistory.dto.response.TeamResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/teams")
public class TeamApiController {

    // 팀 목록 조회 (비회원)
    @GetMapping
    public List<TeamResponse> list() {
        return Arrays.stream(Team.values()).map(TeamResponse::from).toList();
    }
}