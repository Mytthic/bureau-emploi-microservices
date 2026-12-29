package tn.bureauemploi.applicationservice.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.bureauemploi.applicationservice.entity.OutboxEvent;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

	/** The oldest events not sent yet (sent in batches of 50). */
	List<OutboxEvent> findTop50ByPublishedAtIsNullOrderByCreatedAtAsc();

	/** All events of one application, oldest first. */
	List<OutboxEvent> findByAggregateIdOrderByCreatedAtAsc(UUID aggregateId);

	long countByPublishedAtIsNull();
}
