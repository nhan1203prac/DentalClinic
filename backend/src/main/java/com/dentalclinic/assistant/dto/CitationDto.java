package com.dentalclinic.assistant.dto;

// number là số [n] trong câu trả lời
public record CitationDto(int number, Integer documentId, String documentName, String documentType, String location) {
}
