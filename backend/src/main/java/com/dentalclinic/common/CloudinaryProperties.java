package com.dentalclinic.common;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

// Frontend tải ảnh lên Cloudinary rồi gửi link; backend chỉ nhận link thuộc đúng cloud của phòng khám
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.cloudinary")
public class CloudinaryProperties {
    private String cloudName = "";

    // Rỗng -> null (xóa ảnh); có giá trị thì phải là link Cloudinary của phòng khám
    public String normalizeAvatar(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        String trimmed = url.trim();
        if (!isValidImageUrl(trimmed)) {
            throw new AppException(ResponseCode.INVALID_AVATAR_URL);
        }
        return trimmed;
    }

    // Link hợp lệ: https://res.cloudinary.com/<cloud-name>/...
    public boolean isValidImageUrl(String url) {
        if (cloudName == null || cloudName.isBlank()) {
            return false;
        }
        return url.startsWith("https://res.cloudinary.com/" + cloudName + "/") && url.length() <= 255;
    }
}
