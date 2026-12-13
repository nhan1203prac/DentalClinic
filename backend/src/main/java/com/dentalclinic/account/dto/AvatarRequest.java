package com.dentalclinic.account.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AvatarRequest {
    // null hoặc rỗng = xóa ảnh
    private String avatarUrl;
}
