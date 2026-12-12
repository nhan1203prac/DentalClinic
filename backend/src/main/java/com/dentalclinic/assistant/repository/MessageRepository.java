package com.dentalclinic.assistant.repository;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.assistant.entity.Message;

public interface MessageRepository extends JpaRepository<Message, Integer> {
    List<Message> findByConversation_ConversationIdOrderByMessageIdAsc(Integer conversationId);

    // Các tin gần nhất (mới trước) để đưa vào prompt
    List<Message> findByConversation_ConversationIdOrderByMessageIdDesc(Integer conversationId, Pageable pageable);
}
