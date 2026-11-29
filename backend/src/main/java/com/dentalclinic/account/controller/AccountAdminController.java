package com.dentalclinic.account.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.dentalclinic.common.ApiResponse;
import com.dentalclinic.account.dto.AccountLockRequest;
import com.dentalclinic.account.dto.AccountDto;
import com.dentalclinic.account.service.AccountService;

@RestController
@RequestMapping("/admin/tai-khoan")
@PreAuthorize("hasRole('CHU_PHONG_KHAM')")
@RequiredArgsConstructor
public class AccountAdminController {
    private final AccountService accountService;

    @PatchMapping("/{id}/khoa")
    public ApiResponse<AccountDto> lock(@PathVariable Integer id, @Valid @RequestBody AccountLockRequest request) {
        return ApiResponse.success(accountService.setLocked(id, request.getLocked()));
    }
}
