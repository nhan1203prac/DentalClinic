package com.dentalclinic.assistant.controller;

import java.util.List;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.dentalclinic.assistant.dto.AnswerDto;
import com.dentalclinic.assistant.dto.ConversationDto;
import com.dentalclinic.assistant.dto.MessageDto;
import com.dentalclinic.assistant.dto.QuestionRequest;
import com.dentalclinic.assistant.service.AssistantService;
import com.dentalclinic.common.ApiResponse;
import com.dentalclinic.security.UserPrincipal;

// Tra cứu tài liệu nội bộ (BR-60): chỉ nhân viên, bác sĩ, chủ phòng khám; mỗi người chỉ thấy hội thoại của mình
@RestController
@RequestMapping("/tro-ly/hoi-thoai")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('NHAN_VIEN', 'BAC_SI', 'CHU_PHONG_KHAM')")
public class AssistantController {
    private final AssistantService assistantService;

    @GetMapping
    public ApiResponse<List<ConversationDto>> list(@AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(assistantService.conversations(user));
    }

    // Câu hỏi đầu tiên tạo hội thoại mới
    @PostMapping
    public ApiResponse<AnswerDto> start(@Valid @RequestBody QuestionRequest request,
            @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(assistantService.startConversation(request.getQuestion(), user));
    }

    @GetMapping("/{id}/tin-nhan")
    public ApiResponse<List<MessageDto>> messages(@PathVariable Integer id, @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(assistantService.messages(id, user));
    }

    @PostMapping("/{id}/tin-nhan")
    public ApiResponse<AnswerDto> ask(@PathVariable Integer id, @Valid @RequestBody QuestionRequest request,
            @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(assistantService.ask(id, request.getQuestion(), user));
    }
}
