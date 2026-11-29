package com.dentalclinic.assistant.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.assistant.entity.Message;

public interface MessageRepository extends JpaRepository<Message, Integer> {
}
