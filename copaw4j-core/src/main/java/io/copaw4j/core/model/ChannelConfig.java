package io.copaw4j.core.model;

import lombok.Data;

@Data
public class ChannelConfig {
    private TelegramConfig telegram;
    private DingTalkConfig dingtalk;
    private DiscordConfig discord;
    private FeishuConfig feishu;
    private ConsoleConfig console;
}
