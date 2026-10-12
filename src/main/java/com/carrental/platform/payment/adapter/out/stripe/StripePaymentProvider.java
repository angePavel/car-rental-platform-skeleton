package com.carrental.platform.payment.adapter.out.stripe;

import com.carrental.platform.payment.application.port.out.PaymentProviderPort;
import com.carrental.platform.payment.domain.exception.PaymentProviderUnavailableException;
import com.carrental.platform.shared.domain.model.Money;
import com.stripe.StripeClient;
import com.stripe.exception.InvalidRequestException;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;
import com.stripe.model.checkout.Session;
import com.stripe.net.RequestOptions;
import com.stripe.param.RefundCreateParams;
import com.stripe.param.checkout.SessionCreateParams;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.Currency;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Implémentation Stripe du port PaymentProviderPort.
 *
 * ⚠️ C'est le SEUL endroit (avec le webhook) où le SDK Stripe est utilisé : les types Stripe
 * ne sortent jamais de cette classe, ils sont traduits en types neutres du port.
 *
 * Gestion des erreurs :
 *   - refus métier de Stripe (InvalidRequestException : empreinte expirée, page déjà payée…)
 *     → on relit l'objet et on renvoie son état RÉEL, que le service saura interpréter ;
 *   - toute autre erreur (réseau, authentification, panne) → PaymentProviderUnavailableException (503).
 * Les détails Stripe vont dans les logs (avec le request-id pour le support Stripe), jamais au client.
 */
public class StripePaymentProvider implements PaymentProviderPort {

    private static final Logger log = LoggerFactory.getLogger(StripePaymentProvider.class);

    /** Clé de métadonnée qui relie les objets Stripe à notre référence. */
    static final String REFERENCE_METADATA = "reference";

    /** Montants minimum Stripe par devise (https://docs.stripe.com/currencies#minimum-and-maximum-charge-amounts). */
    private static final Map<String, BigDecimal> MINIMUM_AMOUNTS = Map.of("EUR", new BigDecimal("0.50"));

    private final StripeClient client;
    private final StripeApiProperties properties;

    public StripePaymentProvider(StripeClient client, StripeApiProperties properties) {
        this.client = client;
        this.properties = properties;
    }

    @Override
    public Money minimumAmount(Currency currency) {
        BigDecimal minimum = MINIMUM_AMOUNTS.get(currency.getCurrencyCode());
        if (minimum == null) {
            throw new IllegalArgumentException("Devise non prise en charge : " + currency);
        }
        return new Money(minimum, currency);
    }

    // ================================================================
    // Page de paiement (Checkout Session)
    // ================================================================

    @Override
    public ProviderCheckout createCheckout(CheckoutRequest request) {
        String reference = request.reference().toString();
        SessionCreateParams params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                // L'empreinte (capture manuelle) n'est possible qu'avec les moyens de paiement qui la gèrent
                .addAllowedPaymentMethodType(SessionCreateParams.AllowedPaymentMethodType.CARD)
                .addLineItem(SessionCreateParams.LineItem.builder()
                        .setQuantity(1L)
                        .setPriceData(SessionCreateParams.LineItem.PriceData.builder()
                                .setCurrency(request.amount().currency().getCurrencyCode().toLowerCase(Locale.ROOT))
                                .setUnitAmount(request.amount().toMinorUnits())
                                .setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                        .setName(request.description())
                                        .build())
                                .build())
                        .build())
                .setPaymentIntentData(SessionCreateParams.PaymentIntentData.builder()
                        .setCaptureMethod(SessionCreateParams.PaymentIntentData.CaptureMethod.MANUAL)
                        .setDescription(request.description())
                        // ⚠️ Aussi sur le PaymentIntent : ses événements doivent pouvoir être reliés à la référence
                        .putMetadata(REFERENCE_METADATA, reference)
                        .build())
                .putMetadata(REFERENCE_METADATA, reference)
                .setClientReferenceId(reference)
                .setExpiresAt(request.expiresAt().getEpochSecond())
                .setSuccessUrl(properties.successUrl().toString())
                .setCancelUrl(properties.cancelUrl().toString())
                .build();
        try {
            Session session = client.v1().checkout().sessions().create(params, idempotent(request.idempotencyKey()));
            return new ProviderCheckout(session.getId(), URI.create(session.getUrl()),
                    Instant.ofEpochSecond(session.getExpiresAt()));
        } catch (StripeException e) {
            throw unavailable("création de la page de paiement", e);
        }
    }

    @Override
    public CheckoutSnapshot fetchCheckout(String sessionId) {
        try {
            return toSnapshot(client.v1().checkout().sessions().retrieve(sessionId));
        } catch (StripeException e) {
            throw unavailable("lecture de la page de paiement", e);
        }
    }

    @Override
    public CheckoutSnapshot expireCheckout(String sessionId) {
        try {
            return toSnapshot(client.v1().checkout().sessions().expire(sessionId));
        } catch (InvalidRequestException e) {
            // Page déjà payée ou déjà expirée : on renvoie son état réel
            return fetchCheckout(sessionId);
        } catch (StripeException e) {
            throw unavailable("fermeture de la page de paiement", e);
        }
    }

    // ================================================================
    // Paiement (PaymentIntent)
    // ================================================================

    @Override
    public ProviderPaymentSnapshot fetchPayment(String providerPaymentId) {
        try {
            return toSnapshot(client.v1().paymentIntents().retrieve(providerPaymentId));
        } catch (StripeException e) {
            throw unavailable("lecture du paiement", e);
        }
    }

    @Override
    public ProviderPaymentSnapshot capture(String providerPaymentId, String idempotencyKey) {
        try {
            return toSnapshot(client.v1().paymentIntents().capture(providerPaymentId, idempotent(idempotencyKey)));
        } catch (InvalidRequestException e) {
            log.warn("Débit refusé par Stripe pour {} (code {}, request-id {})",
                    providerPaymentId, e.getCode(), e.getRequestId());
            return fetchPayment(providerPaymentId);
        } catch (StripeException e) {
            throw unavailable("débit", e);
        }
    }

    @Override
    public ProviderPaymentSnapshot cancelAuthorization(String providerPaymentId, String idempotencyKey) {
        try {
            return toSnapshot(client.v1().paymentIntents().cancel(providerPaymentId, idempotent(idempotencyKey)));
        } catch (InvalidRequestException e) {
            // Déjà annulé, expiré ou débité : on renvoie l'état réel
            return fetchPayment(providerPaymentId);
        } catch (StripeException e) {
            throw unavailable("libération de l'empreinte", e);
        }
    }

    // ================================================================
    // Remboursement
    // ================================================================

    @Override
    public RefundSnapshot refund(String providerPaymentId, Money amount, String idempotencyKey) {
        RefundCreateParams params = RefundCreateParams.builder()
                .setPaymentIntent(providerPaymentId)
                .setAmount(amount.toMinorUnits())
                .build();
        try {
            return toSnapshot(client.v1().refunds().create(params, idempotent(idempotencyKey)), providerPaymentId);
        } catch (StripeException e) {
            throw unavailable("remboursement", e);
        }
    }

    @Override
    public RefundSnapshot fetchRefund(String refundId) {
        try {
            Refund refund = client.v1().refunds().retrieve(refundId);
            return toSnapshot(refund, refund.getPaymentIntent());
        } catch (StripeException e) {
            throw unavailable("lecture du remboursement", e);
        }
    }

    // ================================================================
    // Traduction Stripe → types neutres du port
    // ================================================================

    private static CheckoutSnapshot toSnapshot(Session session) {
        CheckoutStatus status = switch (session.getStatus()) {
            case "complete" -> CheckoutStatus.COMPLETE;
            case "expired" -> CheckoutStatus.EXPIRED;
            default -> CheckoutStatus.OPEN;
        };
        return new CheckoutSnapshot(session.getId(), status, session.getPaymentIntent());
    }

    private static ProviderPaymentSnapshot toSnapshot(PaymentIntent intent) {
        ProviderPaymentStatus status = switch (intent.getStatus()) {
            case "requires_capture" -> ProviderPaymentStatus.AUTHORIZED;
            case "succeeded" -> ProviderPaymentStatus.CAPTURED;
            case "canceled" -> "expired".equals(intent.getCancellationReason())
                    ? ProviderPaymentStatus.AUTHORIZATION_EXPIRED
                    : ProviderPaymentStatus.CANCELLED;
            default -> ProviderPaymentStatus.AWAITING_PAYMENT;   // requires_payment_method, requires_action, processing…
        };
        return new ProviderPaymentSnapshot(intent.getId(), status, reference(intent.getMetadata()));
    }

    private static RefundSnapshot toSnapshot(Refund refund, String providerPaymentId) {
        RefundStatus status = switch (refund.getStatus()) {
            case "succeeded" -> RefundStatus.SUCCEEDED;
            case "failed", "canceled" -> RefundStatus.FAILED;
            default -> RefundStatus.PENDING;   // pending, requires_action
        };
        Currency currency = Currency.getInstance(refund.getCurrency().toUpperCase(Locale.ROOT));
        Money amount = new Money(BigDecimal.valueOf(refund.getAmount(), currency.getDefaultFractionDigits()), currency);
        return new RefundSnapshot(refund.getId(), status, providerPaymentId, amount);
    }

    private static UUID reference(Map<String, String> metadata) {
        String value = metadata != null ? metadata.get(REFERENCE_METADATA) : null;
        try {
            return value != null ? UUID.fromString(value) : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static RequestOptions idempotent(String idempotencyKey) {
        return RequestOptions.builder().setIdempotencyKey(idempotencyKey).build();
    }

    private static PaymentProviderUnavailableException unavailable(String operation, StripeException e) {
        log.error("Erreur Stripe pendant : {} (code {}, statut HTTP {}, request-id {})",
                operation, e.getCode(), e.getStatusCode(), e.getRequestId());
        return new PaymentProviderUnavailableException(operation, e);
    }
}
