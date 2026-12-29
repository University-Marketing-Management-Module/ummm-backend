package com.ummm.dev3.communication.dto;

/** One line of a chat. sender is VISITOR or BOT; at is an ISO timestamp. */
public record ChatEntry(String sender, String text, String at) {
}
