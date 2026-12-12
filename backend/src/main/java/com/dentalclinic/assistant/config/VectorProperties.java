package com.dentalclinic.assistant.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

// Kho vector PostgreSQL + pgvector (app.vector.*), tách khỏi CSDL MySQL của nghiệp vụ.
// Mật khẩu nằm trong application-local.properties
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.vector")
public class VectorProperties {
    private String url = "jdbc:postgresql://localhost:5432/phong_kham_vector";
    private String username = "postgres";
    private String password = "";
}
