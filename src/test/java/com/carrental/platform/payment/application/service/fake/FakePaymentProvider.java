package com.carrental.platform.payment.application.service.fake;

import com.carrental.platform.payment.application.port.out.PaymentProviderPort;
import com.carrental.platform.payment.domain.exception.PaymentProviderUnavailableException;
import com.carrental.platform.shared.domain.model.Money;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Currency;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Faux prestataire de paiement : simule le comportement de Stripe, sans réseau.
 *
 * Il reproduit ce qui compte pour notre code :
 *   - page de paiement ouverte → payée par le client (empreinte) ou expirée ;
 *   - débit, libération, expiration de l'empreinte, remboursement ;
 *   - idempotence : même clé → même résultat, jamais de double débit ni double remboursement ;
 *   - relecture de l'état réel (fetch*).
 * Les méthodes "côté client / banque" (customerPays, expireAuthorization…) permettent aux tests
 * de simuler ce qui se passe chez Stripe, hors de notre application.
 *
 * Thread-safe : utilisé par les tests d'intégration concurrents.
 */
public class FakePaymentProvider implements PaymentProviderPort {

    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final Map<String, Intent> intents = new ConcurrentHashMap<>();
    private final Map<String, Refund> refunds = new ConcurrentHashMap<>();
    private final Map<String, String> idempotentResults = new ConcurrentHashMap<>();
    private final AtomicInteger sequence = new AtomicInteger();

    private volatile boolean unavailable;
    private volatile RefundStatus nextRefundStatus = RefundStatus.SUCCEEDED;

    private record Session(String id, UUID reference, Money amount, CheckoutStatus status, String paymentId,
                           java.time.Instant expiresAt) {
        Session withStatus(CheckoutStatus newStatus, String newPaymentId) {
            return new Session(id, reference, amount, newStatus, newPaymentId, expiresAt);
        }
    }

    private record Intent(String id, UUID reference, Money amount, ProviderPaymentStatus status) {
        Intent withStatus(ProviderPaymentStatus newStatus) {
            return new Intent(id, reference, amount, newStatus);
        }
    }

    private record Refund(String id, String paymentId, Money amount, RefundStatus status) {
    }

    // ================================================================
    // PaymentProviderPort
    // ================================================================

    @Override
    public Money minimumAmount(Currency currency) {
        return new Money(new BigDecimal("0.50"), currency);
    }

    @Override
    public synchronized ProviderCheckout createCheckout(CheckoutRequest request) {
        failIfUnavailable();
        String sessionId = idempotentResults.computeIfAbsent(request.idempotencyKey(), key -> {
            String id = "cs_test_" + sequence.incrementAndGet();
            sessions.put(id, new Session(id, request.reference(), request.amount(), CheckoutStatus.OPEN, null,
                    request.expiresAt()));
            return id;
        });
        Session session = sessions.get(sessionId);
        return new ProviderCheckout(sessionId, checkoutUrl(sessionId), session.expiresAt());
    }

    @Override
    public CheckoutSnapshot fetchCheckout(String sessionId) {
        failIfUnavailable();
        return snapshot(session(sessionId));
    }

    @Override
    public synchronized CheckoutSnapshot expireCheckout(String sessionId) {
        failIfUnavailable();
        Session session = session(sessionId);
        if (session.status() == CheckoutStatus.OPEN) {
            session = session.withStatus(CheckoutStatus.EXPIRED, null);
            sessions.put(sessionId, session);
        }
        return snapshot(session);
    }

    @Override
    public ProviderPaymentSnapshot fetchPayment(String providerPaymentId) {
        failIfUnavailable();
        return snapshot(intent(providerPaymentId));
    }

    @Override
    public synchronized ProviderPaymentSnapshot capture(String providerPaymentId, String idempotencyKey) {
        failIfUnavailable();
        Intent intent = intent(providerPaymentId);
        if (intent.status() == ProviderPaymentStatus.AUTHORIZED) {
            intent = intent.withStatus(ProviderPaymentStatus.CAPTURED);
            intents.put(providerPaymentId, intent);
        }
        return snapshot(intent);   // refusé (expiré, annulé…) → état réel inchangé
    }

    @Override
    public synchronized ProviderPaymentSnapshot cancelAuthorization(String providerPaymentId, String idempotencyKey) {
        failIfUnavailable();
        Intent intent = intent(providerPaymentId);
        if (intent.status() == ProviderPaymentStatus.AUTHORIZED) {
            intent = intent.withStatus(ProviderPaymentStatus.CANCELLED);
            intents.put(providerPaymentId, intent);
        }
        return snapshot(intent);
    }

    @Override
    public synchronized RefundSnapshot refund(String providerPaymentId, Money amount, String idempotencyKey) {
        failIfUnavailable();
        String refundId = idempotentResults.computeIfAbsent(idempotencyKey, key -> {
            if (intent(providerPaymentId).status() != ProviderPaymentStatus.CAPTURED) {
                throw new IllegalStateException("Remboursement d'un paiement non débité : " + providerPaymentId);
            }
            String id = "re_test_" + sequence.incrementAndGet();
            refunds.put(id, new Refund(id, providerPaymentId, amount, nextRefundStatus));
            return id;
        });
        return snapshot(refunds.get(refundId));
    }

    @Override
    public RefundSnapshot fetchRefund(String refundId) {
        failIfUnavailable();
        return snapshot(refunds.get(refundId));
    }

    // ================================================================
    // Ce qui se passe chez Stripe, hors de l'application (pilotage par les tests)
    // ================================================================

    /** Le client valide la page de paiement : l'empreinte est posée. @return l'id du paiement Stripe */
    public synchronized String customerPays(String sessionId) {
        Session session = session(sessionId);
        String paymentId = "pi_test_" + sequence.incrementAndGet();
        intents.put(paymentId, new Intent(paymentId, session.reference(), session.amount(),
                ProviderPaymentStatus.AUTHORIZED));
        sessions.put(sessionId, session.withStatus(CheckoutStatus.COMPLETE, paymentId));
        return paymentId;
    }

    /** La page expire sans que le client ait payé. */
    public synchronized void checkoutExpires(String sessionId) {
        sessions.put(sessionId, session(sessionId).withStatus(CheckoutStatus.EXPIRED, null));
    }

    /** L'empreinte expire à la banque (≈ 7 jours) : le débit deviendra impossible. */
    public synchronized void expireAuthorization(String paymentId) {
        intents.put(paymentId, intent(paymentId).withStatus(ProviderPaymentStatus.AUTHORIZATION_EXPIRED));
    }

    /** Enregistre un paiement déjà débité (pour les tests qui partent de cet état). */
    public void registerCapturedPayment(String paymentId, UUID reference, Money amount) {
        intents.put(paymentId, new Intent(paymentId, reference, amount, ProviderPaymentStatus.CAPTURED));
    }

    public void nextRefundStatus(RefundStatus status) {
        this.nextRefundStatus = status;
    }

    public synchronized void refundSettles(String refundId, RefundStatus status) {
        Refund refund = refunds.get(refundId);
        refunds.put(refundId, new Refund(refund.id(), refund.paymentId(), refund.amount(), status));
    }

    public void setUnavailable(boolean unavailable) {
        this.unavailable = unavailable;
    }

    // ================================================================
    // Lecture pour les assertions
    // ================================================================

    public Optional<String> sessionIdFor(UUID reference) {
        return sessions.values().stream().filter(s -> s.reference().equals(reference)).map(Session::id).findFirst();
    }

    public long refundCountFor(String paymentId) {
        return refunds.values().stream().filter(r -> r.paymentId().equals(paymentId)).count();
    }

    public ProviderPaymentStatus paymentStatus(String paymentId) {
        return intent(paymentId).status();
    }

    public CheckoutStatus checkoutStatus(String sessionId) {
        return session(sessionId).status();
    }

    // ================================================================
    // Détails
    // ================================================================

    private Session session(String sessionId) {
        Session session = sessions.get(sessionId);
        if (session == null) {
            throw new IllegalArgumentException("Page de paiement inconnue : " + sessionId);
        }
        return session;
    }

    private Intent intent(String paymentId) {
        Intent intent = intents.get(paymentId);
        if (intent == null) {
            throw new IllegalArgumentException("Paiement inconnu : " + paymentId);
        }
        return intent;
    }

    private void failIfUnavailable() {
        if (unavailable) {
            throw new PaymentProviderUnavailableException("simulation", new RuntimeException("prestataire coupé"));
        }
    }

    private static URI checkoutUrl(String sessionId) {
        return URI.create("https://checkout.stripe.test/pay/" + sessionId);
    }

    private static CheckoutSnapshot snapshot(Session session) {
        return new CheckoutSnapshot(session.id(), session.status(), session.paymentId());
    }

    private static ProviderPaymentSnapshot snapshot(Intent intent) {
        return new ProviderPaymentSnapshot(intent.id(), intent.status(), intent.reference());
    }

    private static RefundSnapshot snapshot(Refund refund) {
        return new RefundSnapshot(refund.id(), refund.status(), refund.paymentId(), refund.amount());
    }
}
