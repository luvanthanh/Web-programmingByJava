package com.smartsales.service;

import com.smartsales.dto.ChatConversationResponse;
import com.smartsales.dto.ChatMessageResponse;
import com.smartsales.dto.CreateChatRequest;
import com.smartsales.dto.SendChatMessageRequest;
import com.smartsales.entity.ChatConversation;
import com.smartsales.entity.ChatMessage;
import com.smartsales.entity.Customer;
import com.smartsales.entity.Product;
import com.smartsales.entity.StaffChatPresence;
import com.smartsales.entity.User;
import com.smartsales.repository.ChatConversationRepository;
import com.smartsales.repository.ChatMessageRepository;
import com.smartsales.repository.CustomerRepository;
import com.smartsales.repository.ProductRepository;
import com.smartsales.repository.StaffChatPresenceRepository;
import com.smartsales.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ChatService {

    private final ChatConversationRepository chatConversationRepository;

    private final ChatMessageRepository chatMessageRepository;

    private final StaffChatPresenceRepository staffChatPresenceRepository;

    private final CustomerRepository customerRepository;

    private final UserRepository userRepository;

    private final ProductRepository productRepository;

    public ChatService(
            ChatConversationRepository chatConversationRepository,
            ChatMessageRepository chatMessageRepository,
            StaffChatPresenceRepository staffChatPresenceRepository,
            CustomerRepository customerRepository,
            UserRepository userRepository,
            ProductRepository productRepository
    ) {

        this.chatConversationRepository =
                chatConversationRepository;

        this.chatMessageRepository =
                chatMessageRepository;

        this.staffChatPresenceRepository =
                staffChatPresenceRepository;

        this.customerRepository =
                customerRepository;

        this.userRepository =
                userRepository;

        this.productRepository =
                productRepository;
    }

    @Transactional
    public ChatConversationResponse createConversation(
            Long userId,
            CreateChatRequest request
    ) {

        Customer customer =
                customerRepository
                        .findByUserId(userId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy thông tin khách hàng"
                                )
                        );

        List<ChatConversation.Status> openStatuses =
                List.of(
                        ChatConversation.Status.WAITING,
                        ChatConversation.Status.ASSIGNED,
                        ChatConversation.Status.ACTIVE
                );

        Optional<ChatConversation> existingConversation =
                chatConversationRepository
                        .findFirstByCustomerIdAndStatusInOrderByIdDesc(
                                customer.getId(),
                                openStatuses
                        );

        ChatConversation conversation;

        if (existingConversation.isPresent()) {

            conversation =
                    existingConversation.get();

        } else {

            conversation =
                    new ChatConversation();

            conversation.setCustomer(
                    customer
            );

            conversation.setStatus(
                    ChatConversation.Status.WAITING
            );

            conversation.setRequestedAt(
                    LocalDateTime.now()
            );

            if (
                    request != null
                            && request.getProductId() != null
            ) {

                Product product =
                        productRepository
                                .findById(
                                        request.getProductId()
                                )
                                .orElse(null);

                if (product != null) {

                    conversation.setProduct(
                            product
                    );
                }
            }

            User selectedStaff =
                    findBestOnlineStaff();

            if (selectedStaff != null) {

                conversation.setStaff(
                        selectedStaff
                );

                conversation.setStatus(
                        ChatConversation.Status.ASSIGNED
                );
            }

            conversation =
                    chatConversationRepository.save(
                            conversation
                    );
        }

        if (
                request != null
                        && request.getMessage() != null
                        && !request.getMessage()
                        .trim()
                        .isEmpty()
        ) {

            saveMessage(
                    conversation,
                    customer.getUser(),
                    request.getMessage()
            );
        }

        return toConversationResponse(
                conversation,
                userId
        );
    }

    private User findBestOnlineStaff() {

        LocalDateTime onlineSince =
                LocalDateTime.now()
                        .minusSeconds(30);

        List<StaffChatPresence> onlinePresences =
                staffChatPresenceRepository
                        .findOnlineStaff(
                                onlineSince
                        );

        if (
                onlinePresences == null
                        || onlinePresences.isEmpty()
        ) {

            return null;
        }

        List<User> availableStaff =
                new ArrayList<>();

        for (
                StaffChatPresence presence :
                onlinePresences
        ) {

            if (presence == null) {
                continue;
            }

            User staff =
                    presence.getStaff();

            if (staff == null) {
                continue;
            }

            if (
                    staff.getRole() == null
                            || staff.getRole().getName() == null
                            || !"EMPLOYEE".equalsIgnoreCase(
                            staff.getRole().getName()
                    )
            ) {

                continue;
            }

            if (
                    staff.getStatus()
                            != User.Status.ACTIVE
            ) {

                continue;
            }

            availableStaff.add(
                    staff
            );
        }

        if (availableStaff.isEmpty()) {
            return null;
        }

        User bestStaff = null;

        long lowestLoad =
                Long.MAX_VALUE;

        List<ChatConversation.Status> activeStatuses =
                List.of(
                        ChatConversation.Status.ASSIGNED,
                        ChatConversation.Status.ACTIVE
                );

        for (User staff : availableStaff) {

            long load =
                    chatConversationRepository
                            .countByStaffIdAndStatusIn(
                                    staff.getId(),
                                    activeStatuses
                            );

            if (
                    bestStaff == null
                            || load < lowestLoad
            ) {

                bestStaff =
                        staff;

                lowestLoad =
                        load;
            }
        }

        return bestStaff;
    }

    @Transactional
    public ChatConversationResponse getCurrentConversation(
            Long userId
    ) {

        Customer customer =
                customerRepository
                        .findByUserId(userId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy thông tin khách hàng"
                                )
                        );

        List<ChatConversation.Status> openStatuses =
                List.of(
                        ChatConversation.Status.WAITING,
                        ChatConversation.Status.ASSIGNED,
                        ChatConversation.Status.ACTIVE
                );

        Optional<ChatConversation> conversation =
                chatConversationRepository
                        .findFirstByCustomerIdAndStatusInOrderByIdDesc(
                                customer.getId(),
                                openStatuses
                        );

        if (conversation.isEmpty()) {
            return null;
        }

        return toConversationResponse(
                conversation.get(),
                userId
        );
    }

    @Transactional(readOnly = true)
    public List<ChatConversationResponse> getCustomerConversations(
            Long userId
    ) {

        Customer customer =
                customerRepository
                        .findByUserId(userId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy thông tin khách hàng"
                                )
                        );

        List<ChatConversation> conversations =
                chatConversationRepository
                        .findByCustomerIdOrderByLastMessageAtDescIdDesc(
                                customer.getId()
                        );

        return conversations
                .stream()
                .map(conversation ->
                        toConversationResponse(
                                conversation,
                                userId
                        )
                )
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ChatConversationResponse> getStaffInbox(
            Long staffId
    ) {

        validateEmployee(
                staffId
        );

        List<ChatConversation> waitingConversations =
                chatConversationRepository
                        .findByStatusOrderByRequestedAtAsc(
                                ChatConversation.Status.WAITING
                        );

        List<ChatConversation.Status> assignedStatuses =
                List.of(
                        ChatConversation.Status.ASSIGNED,
                        ChatConversation.Status.ACTIVE
                );

        List<ChatConversation> myActiveConversations =
                chatConversationRepository
                        .findByStaffIdAndStatusInOrderByLastMessageAtDescIdDesc(
                                staffId,
                                assignedStatuses
                        );

        List<ChatConversation> historyConversations =
                chatConversationRepository
                        .findByStaffIdAndStatusOrderByLastMessageAtDescIdDesc(
                                staffId,
                                ChatConversation.Status.CLOSED
                        );

        List<ChatConversation> conversations =
                new ArrayList<>();

        conversations.addAll(
                waitingConversations
        );

        conversations.addAll(
                myActiveConversations
        );

        conversations.addAll(
                historyConversations
        );

        return conversations
                .stream()
                .map(conversation ->
                        toConversationResponse(
                                conversation,
                                staffId
                        )
                )
                .toList();
    }

    @Transactional
    public ChatConversationResponse acceptConversation(
            Long staffId,
            Long conversationId
    ) {

        User staff = validateEmployee(staffId);

        ChatConversation conversation =
                chatConversationRepository.findById(conversationId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy cuộc trò chuyện"
                                )
                        );

        if (conversation.getStatus() == ChatConversation.Status.CLOSED) {
            throw new RuntimeException(
                    "Cuộc trò chuyện đã kết thúc"
            );
        }

        if (conversation.getStaff() != null
                && !conversation.getStaff().getId().equals(staffId)) {
            throw new RuntimeException(
                    "Cuộc trò chuyện này đã được nhân viên khác tiếp nhận"
            );
        }

        boolean firstAcceptance =
                conversation.getStatus()
                        != ChatConversation.Status.ACTIVE;

        conversation.setStaff(staff);
        conversation.setStatus(ChatConversation.Status.ACTIVE);

        if (firstAcceptance) {
            conversation.setAcceptedAt(LocalDateTime.now());
        }

        conversation = chatConversationRepository.save(conversation);

        if (firstAcceptance) {

            String staffName = staff.getFullName();

            if (staffName == null || staffName.trim().isEmpty()) {
                staffName = "nhân viên tư vấn";
            }

            String greeting =
                    "Xin chào bạn! Mình là "
                            + staffName
                            + ", nhân viên tư vấn của SmartSales. "
                            + "Mình có thể giúp gì cho bạn ạ?";

            saveMessage(
                    conversation,
                    staff,
                    greeting
            );
        }

        return toConversationResponse(
                conversation,
                staffId
        );
    }

    @Transactional(readOnly = true)
    public ChatConversationResponse getStaffConversation(
            Long staffId,
            Long conversationId
    ) {

        validateEmployee(
                staffId
        );

        ChatConversation conversation =
                chatConversationRepository
                        .findById(
                                conversationId
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy cuộc trò chuyện"
                                )
                        );

        if (
                conversation.getStaff() != null
                        && !conversation
                        .getStaff()
                        .getId()
                        .equals(staffId)
        ) {

            throw new RuntimeException(
                    "Bạn không có quyền xem cuộc trò chuyện này"
            );
        }

        return toConversationResponse(
                conversation,
                staffId
        );
    }

    @Transactional
    public List<ChatMessageResponse> getMessages(
            Long userId,
            Long conversationId
    ) {

        ChatConversation conversation =
                chatConversationRepository
                        .findById(
                                conversationId
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy cuộc trò chuyện"
                                )
                        );

        validateConversationAccess(
                userId,
                conversation
        );

        chatMessageRepository.markMessagesAsRead(
                conversationId,
                userId
        );

        List<ChatMessage> messages =
                chatMessageRepository
                        .findByConversationIdOrderByIdAsc(
                                conversationId
                        );

        return messages
                .stream()
                .map(this::toMessageResponse)
                .toList();
    }

    @Transactional
    public ChatMessageResponse sendMessage(
            Long userId,
            Long conversationId,
            SendChatMessageRequest request
    ) {

        if (
                request == null
                        || request.getContent() == null
                        || request.getContent()
                        .trim()
                        .isEmpty()
        ) {

            throw new RuntimeException(
                    "Nội dung tin nhắn không được để trống"
            );
        }

        ChatConversation conversation =
                chatConversationRepository
                        .findById(
                                conversationId
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy cuộc trò chuyện"
                                )
                        );

        validateConversationAccess(
                userId,
                conversation
        );

        if (
                conversation.getStatus()
                        == ChatConversation.Status.CLOSED
        ) {

            throw new RuntimeException(
                    "Cuộc trò chuyện đã kết thúc"
            );
        }

        User sender =
                userRepository
                        .findById(
                                userId
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy tài khoản"
                                )
                        );

        ChatMessage message =
                saveMessage(
                        conversation,
                        sender,
                        request.getContent()
                );

        return toMessageResponse(
                message
        );
    }

    private ChatMessage saveMessage(
            ChatConversation conversation,
            User sender,
            String content
    ) {

        ChatMessage message =
                new ChatMessage();

        message.setConversation(
                conversation
        );

        message.setSender(
                sender
        );

        message.setContent(
                content.trim()
        );

        message.setSentAt(
                LocalDateTime.now()
        );

        message =
                chatMessageRepository.save(
                        message
                );

        conversation.setLastMessageAt(
                message.getSentAt()
        );

        chatConversationRepository.save(
                conversation
        );

        return message;
    }

    @Transactional
    public ChatConversationResponse closeConversation(
            Long userId,
            Long conversationId
    ) {

        ChatConversation conversation =
                chatConversationRepository
                        .findById(
                                conversationId
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy cuộc trò chuyện"
                                )
                        );

        validateConversationAccess(
                userId,
                conversation
        );

        conversation.setStatus(
                ChatConversation.Status.CLOSED
        );

        conversation =
                chatConversationRepository.save(
                        conversation
                );

        return toConversationResponse(
                conversation,
                userId
        );
    }

    @Transactional
    public void updateStaffPresence(
            Long staffId
    ) {

        User staff =
                validateEmployee(
                        staffId
                );

        StaffChatPresence presence =
                staffChatPresenceRepository
                        .findByStaffId(
                                staffId
                        )
                        .orElse(null);

        if (presence == null) {

            presence =
                    new StaffChatPresence();

            presence.setStaff(
                    staff
            );
        }

        presence.setLastSeenAt(
                LocalDateTime.now()
        );

        staffChatPresenceRepository.save(
                presence
        );
    }

    private User validateEmployee(
            Long staffId
    ) {

        User staff =
                userRepository
                        .findById(
                                staffId
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy nhân viên"
                                )
                        );

        if (
                staff.getRole() == null
                        || staff.getRole().getName() == null
                        || !"EMPLOYEE".equalsIgnoreCase(
                        staff.getRole().getName()
                )
        ) {

            throw new RuntimeException(
                    "Tài khoản không phải nhân viên"
            );
        }

        if (
                staff.getStatus()
                        != User.Status.ACTIVE
        ) {

            throw new RuntimeException(
                    "Tài khoản nhân viên không hoạt động"
            );
        }

        return staff;
    }

    private void validateConversationAccess(
            Long userId,
            ChatConversation conversation
    ) {

        User user =
                userRepository
                        .findById(
                                userId
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy tài khoản"
                                )
                        );

        String roleName =
                user.getRole() != null
                        ? user.getRole().getName()
                        : null;

        if (
                roleName != null
                        && "CUSTOMER".equalsIgnoreCase(
                        roleName
                )
        ) {

            if (
                    conversation.getCustomer() == null
                            || conversation
                            .getCustomer()
                            .getUser() == null
                            || !conversation
                            .getCustomer()
                            .getUser()
                            .getId()
                            .equals(userId)
            ) {

                throw new RuntimeException(
                        "Bạn không có quyền truy cập cuộc trò chuyện này"
                );
            }

            return;
        }

        if (
                roleName != null
                        && "EMPLOYEE".equalsIgnoreCase(
                        roleName
                )
        ) {

            if (
                    conversation.getStaff() != null
                            && !conversation
                            .getStaff()
                            .getId()
                            .equals(userId)
            ) {

                throw new RuntimeException(
                        "Bạn không có quyền truy cập cuộc trò chuyện này"
                );
            }

            return;
        }

        throw new RuntimeException(
                "Tài khoản không có quyền sử dụng chức năng chat"
        );
    }

    private ChatConversationResponse toConversationResponse(
            ChatConversation conversation,
            Long currentUserId
    ) {

        ChatConversationResponse response =
                new ChatConversationResponse();

        response.setId(
                conversation.getId()
        );

        if (
                conversation.getCustomer() != null
        ) {

            Customer customer =
                    conversation.getCustomer();

            response.setCustomerId(
                    customer.getId()
            );

            if (
                    customer.getUser() != null
            ) {

                response.setCustomerName(
                        customer
                                .getUser()
                                .getFullName()
                );
            }
        }

        if (
                conversation.getStaff() != null
        ) {

            User staff =
                    conversation.getStaff();

            response.setStaffId(
                    staff.getId()
            );

            response.setStaffName(
                    staff.getFullName()
            );
        }

        if (
                conversation.getProduct() != null
        ) {

            Product product =
                    conversation.getProduct();

            response.setProductId(
                    product.getId()
            );

            response.setProductName(
                    product.getName()
            );
        }

        response.setStatus(
                conversation.getStatus() != null
                        ? conversation
                        .getStatus()
                        .name()
                        : null
        );

        response.setRequestedAt(
                conversation.getRequestedAt()
        );

        response.setAcceptedAt(
                conversation.getAcceptedAt()
        );

        response.setLastMessageAt(
                conversation.getLastMessageAt()
        );

        List<Long> conversationIds =
                List.of(
                        conversation.getId()
                );

        long unread =
                chatMessageRepository
                        .countUnreadMessages(
                                conversationIds,
                                currentUserId
                        );

        response.setUnreadCount(
                unread
        );

        return response;
    }

    private ChatMessageResponse toMessageResponse(
            ChatMessage message
    ) {

        ChatMessageResponse response =
                new ChatMessageResponse();

        response.setId(
                message.getId()
        );

        if (
                message.getConversation() != null
        ) {

            response.setConversationId(
                    message
                            .getConversation()
                            .getId()
            );
        }

        if (
                message.getSender() != null
        ) {

            response.setSenderId(
                    message
                            .getSender()
                            .getId()
            );

            response.setSenderName(
                    message
                            .getSender()
                            .getFullName()
            );
        }

        response.setContent(
                message.getContent()
        );

        response.setSentAt(
                message.getSentAt()
        );

        response.setReadAt(
                message.getReadAt()
        );

        return response;
    }
}