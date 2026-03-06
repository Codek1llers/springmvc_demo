package com.smartteaching.repository;

import com.smartteaching.entity.AIMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AIMessageRepository extends JpaRepository<AIMessage, Long> {
    List<AIMessage> findByConversation_Id(Long conversationId);
    List<AIMessage> findByConversation_IdOrderByCreateTime(Long conversationId);
}

