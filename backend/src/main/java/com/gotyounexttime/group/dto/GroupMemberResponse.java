package com.gotyounexttime.group.dto;

import com.gotyounexttime.group.GroupMemberRole;

import java.util.UUID;

public record GroupMemberResponse(
        UUID userId,
        String displayName,
        String email,
        GroupMemberRole role
) {
}
