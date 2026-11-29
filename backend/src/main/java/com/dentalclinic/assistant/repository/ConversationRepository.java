package com.dentalclinic.assistant.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.assistant.entity.Conversation;

public interface ConversationRepository extends JpaRepository<Conversation, Integer> {
}
