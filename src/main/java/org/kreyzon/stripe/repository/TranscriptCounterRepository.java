package org.kreyzon.stripe.repository;

import org.kreyzon.stripe.entity.TranscriptCounter;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TranscriptCounterRepository extends JpaRepository<TranscriptCounter, Long> {
}
