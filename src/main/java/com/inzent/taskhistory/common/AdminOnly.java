package com.inzent.taskhistory.common;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// 관리자만 호출할 수 있는 컨트롤러나 메서드에 붙인다. 검사는 LoginCheckInterceptor가 한다 (I-13)
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface AdminOnly {
}