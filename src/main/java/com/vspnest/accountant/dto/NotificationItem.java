package com.vspnest.accountant.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationItem {
    private String id;
    private String title;
    private String message;
    private String type;
    private Boolean read;
    private String timestamp;
}
