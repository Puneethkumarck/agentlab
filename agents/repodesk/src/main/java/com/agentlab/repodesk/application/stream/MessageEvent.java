package com.agentlab.repodesk.application.stream;

import com.google.gson.JsonElement;

import org.jspecify.annotations.Nullable;

public record MessageEvent(
    String channel,
    @Nullable String channelType,
    @Nullable String user,
    @Nullable String text,
    String ts,
    @Nullable String threadTs,
    @Nullable String botId,
    @Nullable String subtype,
    @Nullable JsonElement edited) {}
