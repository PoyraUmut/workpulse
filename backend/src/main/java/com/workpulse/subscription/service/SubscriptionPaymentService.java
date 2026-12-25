package com.workpulse.subscription.service;

import com.workpulse.subscription.dto.request.ReviewSubscriptionPaymentRequest;
import com.workpulse.subscription.dto.request.SubmitSubscriptionPaymentRequest;
import com.workpulse.subscription.dto.response.SubscriptionPaymentResponse;

import java.util.List;
import java.util.UUID;

public interface SubscriptionPaymentService {

    SubscriptionPaymentResponse submit(SubmitSubscriptionPaymentRequest request);

    List<SubscriptionPaymentResponse> findMine();

    List<SubscriptionPaymentResponse> findPending();

    SubscriptionPaymentResponse approve(UUID paymentId, ReviewSubscriptionPaymentRequest request);

    SubscriptionPaymentResponse reject(UUID paymentId, String reviewNote);

    int captureDueEmployeeCounts();
}
