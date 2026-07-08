package com.vspnest.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OTAChannelResponse {
    private String id;
    private String platform;
    private Boolean isConnected;
    private Boolean syncEnabled;
    private String lastSyncAt;
    private Integer conflictsCount;
}
