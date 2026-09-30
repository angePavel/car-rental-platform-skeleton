package com.carrental.platform.notification.adapter.out.persistence;

import com.carrental.platform.notification.application.port.out.NotificationRepositoryPort;
import com.carrental.platform.notification.domain.model.Notification;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class NotificationPersistenceAdapter implements NotificationRepositoryPort {

    private final NotificationJpaRepository jpaRepository;
    private final NotificationPersistenceMapper mapper;

    public NotificationPersistenceAdapter(NotificationJpaRepository jpaRepository,
                                          NotificationPersistenceMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public Notification save(Notification notification) {
        NotificationEntity saved = jpaRepository.save(mapper.toEntity(notification));
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Notification> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<Notification> findByRecipientId(UUID recipientId) {
        return jpaRepository.findByRecipientIdOrderByCreatedAtDesc(recipientId)
                .stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<Notification> findUnreadByRecipientId(UUID recipientId) {
        return jpaRepository.findByRecipientIdAndReadIsFalseOrderByCreatedAtDesc(recipientId)
                .stream().map(mapper::toDomain).toList();
    }

    @Override
    public long countUnreadByRecipientId(UUID recipientId) {
        return jpaRepository.countByRecipientIdAndReadIsFalse(recipientId);
    }

    @Override
    public boolean deleteById(UUID id) {
        if (!jpaRepository.existsById(id)) return false;
        jpaRepository.deleteById(id);
        return true;
    }
}