package io.github.kanchalvinod.ems.dto;

public record LoginResponse(String accessToken, String tokenType, long expiresIn) {
}