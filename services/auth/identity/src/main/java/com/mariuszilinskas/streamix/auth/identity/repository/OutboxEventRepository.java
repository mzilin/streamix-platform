package com.mariuszilinskas.streamix.auth.identity.repository;

import com.mariuszilinskas.streamix.auth.identity.model.OutboxEvent;
import com.mariuszilinskas.streamix.messaging.repository.OutboxEventRepositoryBase;
import org.springframework.stereotype.Repository;

@Repository
public interface OutboxEventRepository extends OutboxEventRepositoryBase<OutboxEvent> {
}
