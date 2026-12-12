package com.dentalclinic.assistant.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.account.repository.AccountRepository;
import com.dentalclinic.assistant.dto.CitationDto;
import com.dentalclinic.assistant.dto.ConversationDto;
import com.dentalclinic.assistant.dto.MessageDto;
import com.dentalclinic.assistant.entity.Citation;
import com.dentalclinic.assistant.entity.Conversation;
import com.dentalclinic.assistant.entity.FeatureType;
import com.dentalclinic.assistant.entity.Message;
import com.dentalclinic.assistant.entity.SenderType;
import com.dentalclinic.assistant.repository.CitationRepository;
import com.dentalclinic.assistant.repository.ConversationRepository;
import com.dentalclinic.assistant.repository.DocumentRepository;
import com.dentalclinic.assistant.repository.MessageRepository;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.patient.repository.PatientRepository;

// Ghi đọc HOI_THOAI, TIN_NHAN, TRICH_DAN. Mỗi hàm một transaction ngắn để không giữ kết nối CSDL
// trong lúc chờ Gemini; câu hỏi đã lưu vẫn còn khi Gemini lỗi (requirements 4.4 bước 5)
@Service
@RequiredArgsConstructor
public class ConversationStore {
    private static final int MAX_TITLE = 200;

    // Một nguồn được trích: tài liệu và vị trí đoạn
    public record Source(int documentId, String location) {
    }

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final CitationRepository citationRepository;
    private final AccountRepository accountRepository;
    private final DocumentRepository documentRepository;
    private final PatientRepository patientRepository;

    // types: các loại hội thoại người dùng được thấy (BR-60: tóm tắt và phân tích chỉ có ở bác sĩ)
    @Transactional(readOnly = true)
    public List<ConversationDto> list(Integer accountId, Collection<FeatureType> types) {
        return conversationRepository.findByAccount_AccountIdAndFeatureTypeInOrderByConversationIdDesc(accountId, types)
                .stream().map(ConversationStore::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ConversationDto find(Integer conversationId, Integer accountId, Collection<FeatureType> types) {
        return toDto(own(conversationId, accountId, types));
    }

    // patientId chỉ truyền cho tóm tắt hồ sơ và phân tích triệu chứng (BR-63)
    @Transactional
    public ConversationDto create(Integer accountId, FeatureType type, String firstQuestion, Integer patientId) {
        Conversation conversation = new Conversation();
        conversation.setAccount(accountRepository.getReferenceById(accountId));
        conversation.setFeatureType(type);
        if (patientId != null) {
            conversation.setPatient(patientRepository.getReferenceById(patientId));
        }
        String title = firstQuestion.strip().replaceAll("\\s+", " ");
        conversation.setTitle(title.length() <= MAX_TITLE ? title : title.substring(0, MAX_TITLE - 1) + "…");
        return toDto(conversationRepository.saveAndFlush(conversation));
    }

    @Transactional
    public MessageDto saveQuestion(Integer conversationId, String question) {
        Message message = newMessage(conversationId, SenderType.nguoi_dung, question);
        return toDto(message, List.of());
    }

    @Transactional
    public MessageDto saveAnswer(Integer conversationId, String answer, List<Source> sources) {
        Message message = newMessage(conversationId, SenderType.tro_ly, answer);
        List<Citation> citations = new ArrayList<>();
        for (Source source : sources) {
            Citation citation = new Citation();
            citation.setMessage(message);
            citation.setDocument(documentRepository.getReferenceById(source.documentId()));
            citation.setLocation(source.location());
            citations.add(citation);
        }
        citationRepository.saveAll(citations);
        citationRepository.flush();
        return toDto(message, citationRepository.findByMessage_MessageIdInOrderByCitationIdAsc(List.of(message.getMessageId())));
    }

    @Transactional(readOnly = true)
    public List<MessageDto> messages(Integer conversationId, Integer accountId, Collection<FeatureType> types) {
        own(conversationId, accountId, types);
        List<Message> messages = messageRepository.findByConversation_ConversationIdOrderByMessageIdAsc(conversationId);
        Map<Integer, List<Citation>> citations = citationRepository
                .findByMessage_MessageIdInOrderByCitationIdAsc(messages.stream().map(Message::getMessageId).toList())
                .stream().collect(Collectors.groupingBy(c -> c.getMessage().getMessageId()));
        return messages.stream().map(m -> toDto(m, citations.getOrDefault(m.getMessageId(), List.of()))).toList();
    }

    // Các tin gần nhất trước câu hỏi hiện tại, cũ trước mới sau
    @Transactional(readOnly = true)
    public List<MessageDto> recent(Integer conversationId, int limit, Integer beforeMessageId) {
        List<Message> latest = messageRepository.findByConversation_ConversationIdOrderByMessageIdDesc(conversationId,
                PageRequest.of(0, limit + 1));
        List<MessageDto> result = new ArrayList<>(latest.stream()
                .filter(m -> m.getMessageId() < beforeMessageId)
                .limit(limit)
                .map(m -> toDto(m, List.of()))
                .toList());
        Collections.reverse(result);
        return result;
    }

    private Message newMessage(Integer conversationId, SenderType sender, String content) {
        Message message = new Message();
        message.setConversation(conversationRepository.getReferenceById(conversationId));
        message.setSender(sender);
        message.setContent(content);
        return messageRepository.saveAndFlush(message);
    }

    private Conversation own(Integer conversationId, Integer accountId, Collection<FeatureType> types) {
        return conversationRepository.findByConversationIdAndAccount_AccountId(conversationId, accountId)
                .filter(c -> types.contains(c.getFeatureType()))
                .orElseThrow(() -> new AppException(ResponseCode.CONVERSATION_NOT_FOUND));
    }

    private static ConversationDto toDto(Conversation c) {
        return new ConversationDto(c.getConversationId(), c.getTitle(), c.getFeatureType().name(),
                c.getPatient() == null ? null : c.getPatient().getPatientId(), c.getCreatedAt());
    }

    private static MessageDto toDto(Message m, List<Citation> citations) {
        List<CitationDto> items = new ArrayList<>();
        for (int i = 0; i < citations.size(); i++) {
            Citation c = citations.get(i);
            items.add(new CitationDto(i + 1, c.getDocument().getDocumentId(), c.getDocument().getDocumentName(),
                    c.getDocument().getDocumentType().name(), c.getLocation()));
        }
        return new MessageDto(m.getMessageId(), m.getSender().name(), m.getContent(), m.getSentAt(), items);
    }
}
