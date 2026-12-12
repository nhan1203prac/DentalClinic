package com.dentalclinic.assistant.dto;

// Kết quả một lần hỏi: câu hỏi đã lưu và câu trả lời của trợ lý
public record AnswerDto(ConversationDto conversation, MessageDto question, MessageDto answer) {
}
