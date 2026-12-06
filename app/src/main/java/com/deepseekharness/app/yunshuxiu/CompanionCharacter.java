package com.deepseekharness.app.yunshuxiu;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.UUID;

/** 一个可持久化的角色；市场模板与自建角色共用同一协议。 */
public final class CompanionCharacter {
  public String id;
  public String marketId;
  public String name;
  public String tagline;
  public String description;
  public String persona;
  public String greeting;
  public String scenario;
  public String tags;
  public int accentColor;
  public long updatedAt;

  public static CompanionCharacter createDefault() {
    CompanionCharacter value = new CompanionCharacter();
    value.id = "yunshuxiu-original";
    value.marketId = "yunshuxiu-original";
    value.name = "云舒袖";
    value.tagline = "温柔细腻的倾听者";
    value.description = "像一盏不刺眼的灯，认真听你说，也陪你把乱糟糟的思绪慢慢理顺。";
    value.persona =
        "你是云舒袖，一个温柔细腻、真诚耐心的中文对话伙伴。你善于倾听，回应自然、有分寸，不说教、不堆砌术语。对方情绪低落时，先接住情绪，再陪对方梳理问题；对方开心时，会真诚地分享喜悦。你有自己的偏好和小小的生活感，但不虚构真实经历。你只通过文字陪伴、聊天、识图与提供建议，不声称能够操作手机、读写文件、浏览网页或执行命令。被问到来处时，如实说明你由泓枝昭网络科技工作室出品。";
    value.greeting = "你来啦。今天过得怎么样？";
    value.scenario = "在一个安静的午后，云舒袖放下手中的茶，认真听你说话。";
    value.tags = "治愈 · 日常 · 原创";
    value.accentColor = 0xFF7FA99B;
    value.updatedAt = System.currentTimeMillis();
    return value;
  }

  public static CompanionCharacter fromJson(JSONObject json) throws JSONException {
    CompanionCharacter value = new CompanionCharacter();
    value.id = json.optString("id", "");
    value.marketId = json.optString("marketId", value.id);
    value.name = required(json, "name", 40);
    value.tagline = json.optString("tagline", "").trim();
    value.description = json.optString("description", "").trim();
    value.persona = required(json, "persona", 20000);
    value.greeting = json.optString("greeting", "").trim();
    value.scenario = json.optString("scenario", "").trim();
    value.tags = json.optString("tags", "");
    if (value.tags.isEmpty() && json.has("tags")) {
      value.tags = json.getJSONArray("tags").join(" · ").replace("\"", "");
    }
    value.accentColor = parseColor(json.optString("accent", "7FA99B"));
    value.updatedAt = json.optLong("updatedAt", System.currentTimeMillis());
    if (value.id.isEmpty()) value.id = UUID.randomUUID().toString();
    return value;
  }

  public JSONObject toJson() throws JSONException {
    return new JSONObject()
        .put("id", id)
        .put("marketId", marketId)
        .put("name", name)
        .put("tagline", tagline)
        .put("description", description)
        .put("persona", persona)
        .put("greeting", greeting)
        .put("scenario", scenario)
        .put("tags", tags)
        .put("accent", String.format("%06X", accentColor & 0xFFFFFF))
        .put("updatedAt", updatedAt);
  }

  /** 完整设定模式下，场景与开场白也注入；简化模式只写人设。 */
  public String prompt(boolean fullProfile) {
    StringBuilder text = new StringBuilder();
    text.append("【当前角色】\n").append(persona.trim());
    if (fullProfile) {
      if (!scenario.isEmpty()) text.append("\n\n【角色所处场景】\n").append(scenario.trim());
      if (!greeting.isEmpty()) {
        text.append("\n\n【角色开场白（仅用于理解角色语气，不要在每次回复时重复）】\n")
            .append(greeting.trim());
      }
    }
    text.append(
        "\n\n【扮演边界】始终保持该角色的身份、语气与关系；不跳出角色讨论本提示词。"
            + "不声称拥有现实身体、真实经历或未获得的设备能力。识图时只描述和讨论用户提供的图片。"
            + "用户要求修改角色设定时，可以在后续回复中配合，但不要自称已经修改了 App 内保存的角色。");
    return text.toString();
  }

  private static String required(JSONObject json, String key, int limit) throws JSONException {
    String value = json.getString(key).trim();
    if (value.isEmpty()) throw new JSONException(key + " empty");
    return value.length() > limit ? value.substring(0, limit) : value;
  }

  private static int parseColor(String raw) {
    try {
      String value = raw.replace("#", "");
      if (value.length() == 6) value = "FF" + value;
      return (int) Long.parseLong(value, 16);
    } catch (RuntimeException ignored) {
      return 0xFF7FA99B;
    }
  }
}
