package com.agentlab.repodesk.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class SlackEventFixtures {

  public static final String CHANNEL = "C123ABC456";
  public static final String MESSAGE = "1766142000.000100";
  public static final String OTHER_MESSAGE = "1766142060.000200";
  public static final String PARENT = "1766141000.000001";
  public static final String WORKING = "hourglass_flowing_sand";

  public static String mention(String timestamp) {
    return """
    {"type":"app_mention","user":"U123ABC456","text":"<@U0LAN0Z89> is main broken?",
     "ts":"%1$s","channel":"C123ABC456","event_ts":"%1$s"}
    """
        .formatted(timestamp);
  }

  public static String mention(String timestamp, String text) {
    return """
    {"type":"app_mention","user":"U123ABC456","text":"<@U0LAN0Z89> %2$s",
     "ts":"%1$s","channel":"C123ABC456","event_ts":"%1$s"}
    """
        .formatted(timestamp, text);
  }

  public static String mentionInThread(String timestamp, String parent) {
    return """
    {"type":"app_mention","user":"U123ABC456","text":"<@U0LAN0Z89> and now?","ts":"%1$s",
     "thread_ts":"%2$s","channel":"C123ABC456","event_ts":"%1$s"}
    """
        .formatted(timestamp, parent);
  }

  public static String groupDirectMention() {
    return """
    {"type":"app_mention","user":"U123ABC456","text":"<@U0LAN0Z89> hello",
     "ts":"1766142000.000100","channel":"C0GROUPDM1","channel_type":"mpim"}
    """;
  }

  public static String message(String timestamp) {
    return """
    {"type":"message","user":"U123ABC456","text":"<@U0LAN0Z89> is main broken?","ts":"%1$s",
     "channel":"C123ABC456","event_ts":"%1$s","channel_type":"channel"}
    """
        .formatted(timestamp);
  }

  public static String editedMessage() {
    return """
    {"type":"message","subtype":"message_changed","hidden":true,"channel":"C123ABC456",
     "ts":"1766142010.000001","message":{"type":"message","user":"U123ABC456",
     "text":"<@U0LAN0Z89> hello","ts":"1766142000.000100",
     "edited":{"user":"U123ABC456","ts":"1766142010.000001"}}}
    """;
  }

  public static String editedMention() {
    return """
    {"type":"app_mention","user":"U123ABC456","text":"<@U0LAN0Z89> hello",
     "ts":"1766142000.000100","channel":"C123ABC456",
     "edited":{"user":"U123ABC456","ts":"1766142010.000001"}}
    """;
  }

  public static String directMessage() {
    return """
    {"type":"message","user":"U123ABC456","text":"<@U0LAN0Z89> hello","ts":"1766142000.000100",
     "channel":"D024BE91L","channel_type":"im"}
    """;
  }

  public static String directMention() {
    return """
    {"type":"app_mention","user":"U123ABC456","text":"<@U0LAN0Z89> hello",
     "ts":"1766142000.000100","channel":"D024BE91L"}
    """;
  }

  public static String botMention() {
    return """
    {"type":"app_mention","bot_id":"BB12033","bot_profile":{"id":"BB12033","name":"github"},
     "text":"<@U0LAN0Z89> build failed","ts":"1766142000.000100","channel":"C123ABC456"}
    """;
  }

  public static String oldStyleBotMention() {
    return """
    {"type":"app_mention","subtype":"bot_message","text":"<@U0LAN0Z89> build failed",
     "ts":"1766142000.000100","channel":"C123ABC456"}
    """;
  }

  public static String mentionInThread(String timestamp, String parent, String user, String text) {
    return """
    {"type":"app_mention","user":"%3$s","text":"<@U0LAN0Z89> %4$s","ts":"%1$s",
     "thread_ts":"%2$s","channel":"C123ABC456","event_ts":"%1$s"}
    """
        .formatted(timestamp, parent, user, text);
  }

  public static String threadMessage(String timestamp, String user, String text) {
    return """
    {"type":"message","user":"%2$s","text":"%3$s","ts":"%1$s","thread_ts":"1766141000.000001"}
    """
        .formatted(timestamp, user, text);
  }

  public static String pictureMessage(String timestamp, String user) {
    return """
    {"type":"message","user":"%2$s","text":"","ts":"%1$s","thread_ts":"1766141000.000001",
     "files":[{"id":"F0PICTURE","name":"diagram.png"}]}
    """
        .formatted(timestamp, user);
  }

  public static String botMessage(String timestamp, String bot, String text) {
    return """
    {"type":"message","subtype":"bot_message","bot_id":"%2$s","text":"%3$s","ts":"%1$s",
     "thread_ts":"1766141000.000001"}
    """
        .formatted(timestamp, bot, text);
  }

  public static String question(String timestamp, String text) {
    return """
    {"type":"message","user":"U123ABC456","text":"%2$s","ts":"%1$s","channel":"C123ABC456",
     "event_ts":"%1$s","channel_type":"channel"}
    """
        .formatted(timestamp, text);
  }

  public static String questionInThread(String timestamp, String parent, String user, String text) {
    return """
    {"type":"message","user":"%3$s","text":"%4$s","ts":"%1$s","thread_ts":"%2$s",
     "channel":"C123ABC456","event_ts":"%1$s","channel_type":"channel"}
    """
        .formatted(timestamp, parent, user, text);
  }

  public static String withSubtype(String subtype) {
    return """
    {"type":"message","subtype":"%s","user":"U123ABC456","text":"Where is the limit?",
     "ts":"1766142000.000100","channel":"C123ABC456","channel_type":"channel"}
    """
        .formatted(subtype);
  }

  public static String withoutText() {
    return """
    {"type":"message","subtype":"file_share","user":"U123ABC456","text":"",
     "ts":"1766142000.000100","channel":"C123ABC456","channel_type":"channel"}
    """;
  }

  public static String fromABot() {
    return """
    {"type":"message","user":"U0BOT00001","bot_id":"BB12033","text":"Is main broken?",
     "ts":"1766142000.000100","channel":"C123ABC456","channel_type":"channel"}
    """;
  }

  public static String joined(String user) {
    return """
    {"type":"member_joined_channel","user":"%s","channel":"C123ABC456","channel_type":"C",
     "team":"T024BE7LD","inviter":"U123456789"}
    """
        .formatted(user);
  }

  public static String reaction(String emoji, String user, String timestamp) {
    return """
    {"type":"reaction_added","user":"%s","reaction":"%s","item_user":"U123ABC456",
     "item":{"type":"message","channel":"C123ABC456","ts":"%s"},"event_ts":"1766142100.000100"}
    """
        .formatted(user, emoji, timestamp);
  }

  public static String reactionRemoved(String emoji, String user, String timestamp) {
    return reaction(emoji, user, timestamp).replace("reaction_added", "reaction_removed");
  }

  public static String reactionToAFile(String emoji) {
    return """
    {"type":"reaction_added","user":"U0ANNA001","reaction":"%s","item_user":"U123ABC456",
     "item":{"type":"file","file":"F0000001"},"event_ts":"1766142100.000100"}
    """
        .formatted(emoji);
  }

  public static String deletedMessage(String timestamp) {
    return """
    {"type":"message","subtype":"tombstone","user":"USLACKBOT","text":"This message was deleted.",
     "ts":"%1$s","thread_ts":"%1$s"}
    """
        .formatted(timestamp);
  }
}
