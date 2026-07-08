package com.vspnest.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationCreateRequest {
    private Long userId;
    private String title;
    private String message;
    private String type;
    private String referenceType;
    private String referenceId;
}
