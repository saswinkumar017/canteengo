package com.canteengo.security;

import com.canteengo.model.entity.User;
import com.canteengo.security.dto.TokenPair;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TokenPairBuilder {

    private final JwtUtil jwtUtil;

    public TokenPair generateTokenPair(User user) {
        String accessToken = jwtUtil.generateAccessToken(user);
        String refreshToken = jwtUtil.generateRefreshToken(user);
        return TokenPair.of(
                accessToken,
                refreshToken,
                jwtUtil.getAccessTokenExpirationSeconds()
        );
    }
}
