package com.vspnest.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class UserListItem {
    private String id;
    private String name;
    private String email;
}
