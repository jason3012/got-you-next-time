package com.gotyounexttime.bank.dto;

import java.time.Instant;

public record SyncResponse(int added, int modified, int removed, Instant syncedAt) {
}
