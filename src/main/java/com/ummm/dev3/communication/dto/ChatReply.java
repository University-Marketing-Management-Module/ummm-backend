package com.ummm.dev3.communication.dto;

/** Bot answer returned to the public widget. */
public record ChatReply(String sessionId, String reply, boolean handedOver) {
}
