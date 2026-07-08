package com.vspnest.superadmin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GlobalSettingsUpdateRequest {
    private Integer taxRate;
    private Integer depositRate;
    private Boolean multiPropertyEnabled;
    private GlobalSettings.CancellationPolicy cancellationPolicy;
}
