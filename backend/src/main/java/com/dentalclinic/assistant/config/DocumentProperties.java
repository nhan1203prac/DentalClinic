package com.dentalclinic.assistant.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

// Nơi lưu file tài liệu tải lên (app.document.*); thư mục storage/ không đưa lên git
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.document")
public class DocumentProperties {
    private String storageDir = "storage/tai-lieu";
}
