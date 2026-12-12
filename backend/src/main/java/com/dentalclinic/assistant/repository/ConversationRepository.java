package com.dentalclinic.assistant.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.assistant.entity.Conversation;
import com.dentalclinic.assistant.entity.FeatureType;

public interface ConversationRepository extends JpaRepository<Conversation, Integer> {
    List<Conversation> findByAccount_AccountIdAndFeatureTypeInOrderByConversationIdDesc(Integer accountId,
            Collection<FeatureType> featureTypes);

    Optional<Conversation> findByConversationIdAndAccount_AccountId(Integer conversationId, Integer accountId);
}
