package com.carrental.platform.payment.application.port.out;

import java.util.UUID;

public interface UserLookupPort {

    boolean exists(UUID userId);
}