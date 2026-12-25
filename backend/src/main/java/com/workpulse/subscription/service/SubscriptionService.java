package com.workpulse.subscription.service;

import com.workpulse.subscription.dto.response.SubscriptionResponse;
import com.workpulse.subscription.entity.Subscription;
import com.workpulse.organization.entity.Organization;

public interface SubscriptionService {

    Subscription initializeTrial(Organization organization);

    SubscriptionResponse getCurrent();

    SubscriptionResponse scheduleCancellation();
}
