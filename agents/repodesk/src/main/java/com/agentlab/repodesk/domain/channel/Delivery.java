package com.agentlab.repodesk.domain.channel;

public record Delivery(MessageRef message, DeliveryKind kind, DeliveryStatus status) {}
