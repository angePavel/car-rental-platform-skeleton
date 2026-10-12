package com.carrental.platform.payment.application.service.fake;

import com.carrental.platform.payment.application.port.out.ProcessedProviderEventPort;

import java.util.HashSet;
import java.util.Set;

public class FakeProcessedProviderEvents implements ProcessedProviderEventPort {

    private final Set<String> processed = new HashSet<>();

    @Override
    public boolean markAsProcessed(String eventId) {
        return processed.add(eventId);
    }
}
