package com.dentalclinic.assistant.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.assistant.entity.Document;

public interface DocumentRepository extends JpaRepository<Document, Integer> {
}
