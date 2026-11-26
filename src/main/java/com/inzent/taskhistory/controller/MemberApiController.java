package com.inzent.taskhistory.controller;

import com.inzent.taskhistory.dto.IdResponse;
import com.inzent.taskhistory.dto.SignupRequest;
import com.inzent.taskhistory.service.MemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberApiController {

    private final MemberService memberService;

    // API-02 회원가입 (비회원)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IdResponse signup(@Valid @RequestBody SignupRequest request) {
        return new IdResponse(memberService.signup(request));
    }
}