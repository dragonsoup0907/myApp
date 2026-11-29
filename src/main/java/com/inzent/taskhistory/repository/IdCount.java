package com.inzent.taskhistory.repository;

// group by 결과 한 줄: 기준 id(스페이스·에픽·업무·회원)와 건수
// 쿼리 결과를 Object[] 대신 이름 있는 값으로 받으려고 record로 둔다
public record IdCount(Long id, long count) {
}
