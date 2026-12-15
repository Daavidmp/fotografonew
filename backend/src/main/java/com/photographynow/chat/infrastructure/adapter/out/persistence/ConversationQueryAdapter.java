package com.photographynow.chat.infrastructure.adapter.out.persistence;

import com.photographynow.chat.application.ConversationSummary;
import com.photographynow.chat.application.Paging;
import com.photographynow.chat.application.port.out.ListConversationsPort;
import com.photographynow.chat.domain.Conversation;
import com.photographynow.chat.domain.ConversationId;
import com.photographynow.chat.domain.ConversationKind;
import com.photographynow.chat.domain.Message;
import com.photographynow.chat.domain.MessageId;
import com.photographynow.chat.domain.MessageKind;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Lista de chats: para cada conversación, el último mensaje y los no leídos, en una sola consulta.
 * Se escribe en SQL porque es una consulta de lectura con una subconsulta lateral; hacerlo con JPA exigiría
 * una consulta por conversación.
 */
@Component
class ConversationQueryAdapter implements ListConversationsPort {

    private static final String SUMMARY_SQL = """
            SELECT c.id, c.kind, c.correction_id, c.created_at,
                   (SELECT count(*) FROM messages m
                     WHERE m.conversation_id = c.id AND m.sender_id <> :me
                       AND (p.last_read_at IS NULL OR m.created_at > p.last_read_at)) AS unread,
                   lm.id AS lm_id, lm.sender_id AS lm_sender, lm.kind AS lm_kind, lm.body AS lm_body,
                   lm.photo_id AS lm_photo, lm.created_at AS lm_at
              FROM conversation_participants p
              JOIN conversations c ON c.id = p.conversation_id
              LEFT JOIN LATERAL (SELECT id, sender_id, kind, body, photo_id, created_at FROM messages
                                  WHERE conversation_id = c.id
                                  ORDER BY created_at DESC, id DESC LIMIT 1) lm ON true
             WHERE p.user_id = :me
             ORDER BY COALESCE(lm.created_at, c.created_at) DESC, c.id DESC
             LIMIT :size OFFSET :offset
            """;

    private final JdbcClient jdbc;

    ConversationQueryAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<ConversationSummary> findByParticipant(UUID userId, Paging paging) {
        List<Row> rows = jdbc.sql(SUMMARY_SQL)
                .param("me", userId).param("size", paging.size()).param("offset", paging.offset())
                .query(ConversationQueryAdapter::mapRow).list();
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<UUID, Set<UUID>> participants = participantsOf(rows.stream().map(Row::id).toList());
        return rows.stream().map(row -> {
            Conversation conversation = Conversation.restore(new ConversationId(row.id()), ConversationKind.valueOf(row.kind()),
                    row.correctionId(), participants.getOrDefault(row.id(), Set.of()), row.createdAt().toInstant());
            Optional<Message> last = row.lastMessageId() == null ? Optional.empty()
                    : Optional.of(Message.restore(new MessageId(row.lastMessageId()), new ConversationId(row.id()),
                            row.lastSender(), MessageKind.valueOf(row.lastKind()), row.lastBody(), row.lastPhoto(),
                            row.lastAt().toInstant()));
            return new ConversationSummary(conversation, last, row.unread());
        }).toList();
    }

    private Map<UUID, Set<UUID>> participantsOf(List<UUID> conversationIds) {
        Map<UUID, Set<UUID>> byConversation = new HashMap<>();
        jdbc.sql("SELECT conversation_id, user_id FROM conversation_participants WHERE conversation_id IN (:ids) ORDER BY user_id")
                .param("ids", conversationIds)
                .query((rs, n) -> Map.entry(rs.getObject("conversation_id", UUID.class), rs.getObject("user_id", UUID.class)))
                .list()
                .forEach(pair -> byConversation.computeIfAbsent(pair.getKey(), k -> new LinkedHashSet<>()).add(pair.getValue()));
        return byConversation;
    }

    private static Row mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new Row(rs.getObject("id", UUID.class), rs.getString("kind"), rs.getObject("correction_id", UUID.class),
                rs.getObject("created_at", OffsetDateTime.class), rs.getInt("unread"),
                rs.getObject("lm_id", UUID.class), rs.getObject("lm_sender", UUID.class), rs.getString("lm_kind"),
                rs.getString("lm_body"), rs.getObject("lm_photo", UUID.class), rs.getObject("lm_at", OffsetDateTime.class));
    }

    private record Row(UUID id, String kind, UUID correctionId, OffsetDateTime createdAt, int unread,
                       UUID lastMessageId, UUID lastSender, String lastKind, String lastBody, UUID lastPhoto,
                       OffsetDateTime lastAt) {
    }
}
