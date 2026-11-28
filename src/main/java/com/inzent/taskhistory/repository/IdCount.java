package com.inzent.taskhistory.repository;

// group by 결과 한 줄: 기준 id(스페이스·에픽·업무·회원)와 건수
public record IdCount(Long id, long count) {
}
