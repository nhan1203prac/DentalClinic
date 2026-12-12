package com.dentalclinic.assistant.controller;

import java.nio.charset.StandardCharsets;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.dentalclinic.assistant.dto.DocumentDto;
import com.dentalclinic.assistant.entity.DocumentType;
import com.dentalclinic.assistant.service.DocumentService;
import com.dentalclinic.common.ApiResponse;
import com.dentalclinic.security.UserPrincipal;

// Quản lý tài liệu của trợ lý. Loại tài liệu được xem và được sửa theo vai trò kiểm tra trong DocumentService (BR-61)
@RestController
@RequestMapping("/tai-lieu")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('NHAN_VIEN', 'BAC_SI', 'CHU_PHONG_KHAM')")
public class DocumentController {
    private final DocumentService documentService;

    @GetMapping
    public ApiResponse<List<DocumentDto>> list(@AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(documentService.list(user));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('NHAN_VIEN', 'CHU_PHONG_KHAM')")
    public ApiResponse<DocumentDto> upload(@RequestPart("file") MultipartFile file,
            @RequestParam(name = "loaiTaiLieu") DocumentType type,
            @RequestParam(name = "tenTaiLieu", required = false) String name,
            @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(documentService.upload(file, type, name, user));
    }

    @PutMapping(path = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('NHAN_VIEN', 'CHU_PHONG_KHAM')")
    public ApiResponse<DocumentDto> replace(@PathVariable Integer id, @RequestPart("file") MultipartFile file,
            @RequestParam(name = "tenTaiLieu", required = false) String name,
            @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(documentService.replace(id, file, name, user));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('NHAN_VIEN', 'CHU_PHONG_KHAM')")
    public ApiResponse<DocumentDto> delete(@PathVariable Integer id, @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(documentService.delete(id, user));
    }

    @GetMapping("/{id}/file")
    public ResponseEntity<Resource> file(@PathVariable Integer id, @AuthenticationPrincipal UserPrincipal user) {
        DocumentService.StoredFile stored = documentService.file(id, user);
        ContentDisposition disposition = ContentDisposition.inline()
                .filename(stored.downloadName(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(stored.contentType()))
                .body(new FileSystemResource(stored.path()));
    }
}
