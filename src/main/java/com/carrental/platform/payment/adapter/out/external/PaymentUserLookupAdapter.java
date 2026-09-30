package com.carrental.platform.payment.adapter.out.external;

import com.carrental.platform.payment.application.port.out.UserLookupPort;
import com.carrental.platform.user.application.port.in.UserQueryUseCase;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class PaymentUserLookupAdapter implements UserLookupPort {

    private final UserQueryUseCase userQueryUseCase;

    public PaymentUserLookupAdapter(UserQueryUseCase userQueryUseCase) {
        this.userQueryUseCase = userQueryUseCase;
    }

    @Override
    public boolean exists(UUID userId) {
        return userQueryUseCase.findById(userId).isPresent();
    }
}