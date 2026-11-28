package com.inzent.taskhistory.common;

import java.util.Locale;

// 이메일은 앞뒤 공백을 지우고 소문자로 저장·비교한다 (Hong@a.com과 hong@a.com은 같은 이메일)
public final class EmailNormalizer {

    public static String normalize(String email) {
        if (email == null) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private EmailNormalizer() {}
}
