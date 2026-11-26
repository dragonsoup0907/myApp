package com.inzent.taskhistory.common;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// 관리자 여부를 확인하는 Annotation. 검사는 LoginCheckInterceptor가 한다
@Target({ElementType.METHOD, ElementType.TYPE}) // 적용대상 : method, class
@Retention(RetentionPolicy.RUNTIME) // 실행중에도 유지
public @interface AdminOnly { // @AdminOnly 어노테이션 만들기
}