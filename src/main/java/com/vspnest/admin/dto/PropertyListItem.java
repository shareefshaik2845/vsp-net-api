package com.vspnest.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PropertyListItem {
    private String id;
    private String name;
    private String tagline;
    private String location;
    private String image;
    private Boolean isActive;
    private Boolean currentProperty;
}
