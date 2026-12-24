package com.gotyounexttime.bank.dto;

import java.time.Instant;

public record LinkTokenResponse(String linkToken, Instant expiration) {
}
