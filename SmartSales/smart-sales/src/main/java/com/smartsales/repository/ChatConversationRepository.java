package com.smartsales.repository;

import com.smartsales.entity.ChatConversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ChatConversationRepository
        extends JpaRepository<ChatConversation, Long> {

    List<ChatConversation> findByCustomerIdOrderByLastMessageAtDescIdDesc(
            Long customerId
    );

    Optional<ChatConversation> findFirstByCustomerIdAndStatusInOrderByIdDesc(
            Long customerId,
            List<ChatConversation.Status> statuses
    );

    List<ChatConversation> findByStaffIdAndStatusInOrderByLastMessageAtDescIdDesc(
            Long staffId,
            List<ChatConversation.Status> statuses
    );

    List<ChatConversation> findByStaffIdAndStatusOrderByLastMessageAtDescIdDesc(
            Long staffId,
            ChatConversation.Status status
    );

    long countByStaffIdAndStatusIn(
            Long staffId,
            List<ChatConversation.Status> statuses
    );

    List<ChatConversation> findByStatusOrderByRequestedAtAsc(
            ChatConversation.Status status
    );

    Optional<ChatConversation> findByIdAndCustomerId(
            Long id,
            Long customerId
    );

    Optional<ChatConversation> findByIdAndStaffId(
            Long id,
            Long staffId
    );

    @Query("""
        SELECT c
        FROM ChatConversation c
        WHERE c.status IN :statuses
        ORDER BY
            CASE
                WHEN c.status = com.smartsales.entity.ChatConversation$Status.WAITING
                THEN 0
                ELSE 1
            END,
            c.lastMessageAt DESC,
            c.requestedAt DESC
    """)
    List<ChatConversation> findInboxConversations(
            @Param("statuses")
            List<ChatConversation.Status> statuses
    );
}