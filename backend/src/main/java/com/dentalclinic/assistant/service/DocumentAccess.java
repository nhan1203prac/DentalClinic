package com.dentalclinic.assistant.service;

import java.util.EnumSet;
import java.util.Set;
import com.dentalclinic.account.entity.Role;
import com.dentalclinic.assistant.entity.DocumentType;
import com.dentalclinic.security.UserPrincipal;

// BR-61: loại tài liệu mỗi vai trò được xem và tra cứu. Dùng chung cho quản lý tài liệu và tìm kiếm của trợ lý
public final class DocumentAccess {
    private static final Set<DocumentType> STAFF_TYPES =
            EnumSet.of(DocumentType.bang_gia, DocumentType.chinh_sach, DocumentType.quy_trinh);

    private DocumentAccess() {
    }

    public static Set<DocumentType> allowedTypes(UserPrincipal user) {
        String role = user.getRole();
        if (Role.bac_si.name().equals(role) || Role.chu_phong_kham.name().equals(role)) {
            return EnumSet.allOf(DocumentType.class);
        }
        if (Role.nhan_vien.name().equals(role)) {
            return EnumSet.copyOf(STAFF_TYPES);
        }
        return EnumSet.noneOf(DocumentType.class);
    }

    // Tải lên, thay, xóa: chủ phòng khám mọi loại; nhân viên chỉ loại mình được xem; bác sĩ chỉ xem
    public static boolean canManage(UserPrincipal user, DocumentType type) {
        String role = user.getRole();
        if (Role.chu_phong_kham.name().equals(role)) {
            return true;
        }
        return Role.nhan_vien.name().equals(role) && STAFF_TYPES.contains(type);
    }
}
