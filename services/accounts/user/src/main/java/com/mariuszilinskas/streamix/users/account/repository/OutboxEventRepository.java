package com.mariuszilinskas.streamix.users.account.repository;

import com.mariuszilinskas.streamix.messaging.repository.OutboxEventRepositoryBase;
import com.mariuszilinskas.streamix.users.account.model.OutboxEvent;
import org.springframework.stereotype.Repository;

@Repository
public interface OutboxEventRepository extends OutboxEventRepositoryBase<OutboxEvent> {
}
