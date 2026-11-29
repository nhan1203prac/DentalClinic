package com.dentalclinic.assistant.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.assistant.entity.Citation;

public interface CitationRepository extends JpaRepository<Citation, Integer> {
}
