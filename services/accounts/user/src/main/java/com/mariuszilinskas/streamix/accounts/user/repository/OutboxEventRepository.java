package com.mariuszilinskas.streamix.accounts.user.repository;

import com.mariuszilinskas.streamix.accounts.user.model.OutboxEvent;
import com.mariuszilinskas.streamix.messaging.repository.OutboxEventRepositoryBase;
import org.springframework.stereotype.Repository;

@Repository
public interface OutboxEventRepository extends OutboxEventRepositoryBase<OutboxEvent> {
}
