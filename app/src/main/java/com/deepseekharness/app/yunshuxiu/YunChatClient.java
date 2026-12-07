package com.deepseekharness.app.yunshuxiu;

import android.content.Context;

import com.deepseekharness.app.core.HarnessController;
import com.deepseekharness.app.util.PreviewPageSession;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 云舒袖聊天通道：只调用本机已运行、绑定当前 generation 的 Host 会话接口。
 * 不触碰手机操控围栏，不启动 Web，不持有任何工作型工具能力。
 */
public final class YunChatClient {
  /** 一条可见对话消息。seq 是事件身份，不做位置推断。 */
  public record Message(long seq, long time, boolean fromUser, String text, String reasoning) {}

  /** chat.wait 的返回：轮询原语，reason 说明为何停止。 */
  public record Wait(
      String reason, long cursor, boolean running, List<String> pendingInput,
      boolean truncated, List<Message> messages) {}

  /** chat.events 的一页历史。 */
  public record Page(long cursor, boolean hasMore, List<Message> messages) {}

  private static final int MAX_RESPONSE = 2 * 1024 * 1024;

  private final Context context;
  private final HarnessController harness;
  private final PreviewPageSession.Identity page;
  private final long generation;
  private final String authUrl;
  private String cookie;
  private String hostInstanceId;

  public YunChatClient(Context context) throws IOException {
    this.context = context.getApplicationContext();
    harness = HarnessController.get(context);
    page = harness.getReadyWebPageIdentity();
    if (page == null) throw new IOException("LOCAL_DSH_NOT_READY");
    generation = page.generation();
    authUrl = page.authUrl();
  }

  public long generation() {
    return generation;
  }

  public boolean current() {
    return page.equals(harness.getReadyWebPageIdentity());
  }

  /** 会话列表；hostInstanceId 由插件在首次调用时给出并在此记住。 */
  public JSONArray listSessions() throws IOException {
    JSONObject value = call("sessions.list", new JSONObject());
    hostInstanceId = value.optString("hostInstanceId", "");
    JSONArray items = value.optJSONArray("items");
    return items == null ? new JSONArray() : items;
  }

  public String createSession() throws IOException {
    JSONObject value = call("sessions.create", withHost(new JSONObject()));
    hostInstanceId = value.optString("hostInstanceId", hostInstanceId);
    String sessionId = value.optString("sessionId", "");
    if (sessionId.isEmpty()) throw new IOException("CHAT_SESSION_ID_MISSING");
    return sessionId;
  }

  /** 发送一条纯文本消息。mode 固定 queue：酒馆聊天不把消息插进运行中的轮次。 */
  public void send(String sessionId, String text) throws IOException {
    if (text == null || text.trim().isEmpty()) throw new IOException("PROMPT_INVALID");
    JSONObject args = withHost(new JSONObject());
    put(args, "sessionId", sessionId);
    put(args, "requestId", UUID.randomUUID().toString());
    put(args, "mode", "queue");
    put(args, "text", text);
    call("sessions.send", args);
  }

  public void cancel(String sessionId) throws IOException {
    JSONObject args = withHost(new JSONObject());
    put(args, "sessionId", sessionId);
    call("sessions.cancel", args);
  }

  /**
   * 阻塞轮询：直到本轮停止、有待用户输入、或超时。
   * afterSeq 是助手输出的排他游标，传 -1 表示取全部可用助手消息。
   */
  public Wait wait(String sessionId, int timeoutMs, long afterSeq, int maxMessages)
      throws IOException {
    JSONObject args = withHost(new JSONObject());
    put(args, "sessionId", sessionId);
    put(args, "timeoutMs", timeoutMs);
    put(args, "afterSeq", afterSeq);
    put(args, "maxMessages", maxMessages);
    JSONObject value = call("chat.wait", args);
    List<String> pending = new ArrayList<>();
    JSONArray raw = value.optJSONArray("pendingInput");
    if (raw != null) {
      for (int i = 0; i < raw.length(); i++) pending.add(raw.optString(i));
    }
    return new Wait(
        value.optString("reason", "timeout"),
        value.optLong("cursor", -1),
        value.optBoolean("running", false),
        pending,
        value.optBoolean("truncated", false),
        messages(value.optJSONArray("messages")));
  }

  /** 向前翻历史：beforeSeq 为排他下界，缺省取最近一页。 */
  public Page events(String sessionId, Integer beforeSeq, Integer throughSeq, int maxMessages)
      throws IOException {
    JSONObject args = withHost(new JSONObject());
    put(args, "sessionId", sessionId);
    put(args, "maxMessages", maxMessages);
    if (beforeSeq != null) put(args, "beforeSeq", beforeSeq);
    if (throughSeq != null) put(args, "throughSeq", throughSeq);
    JSONObject value = call("chat.events", args);
    return new Page(
        value.optLong("cursor", -1),
        value.optBoolean("hasMore", false),
        messages(value.optJSONArray("messages")));
  }

  private static void put(JSONObject target, String key, Object value) throws IOException {
    try {
      target.put(key, value);
    } catch (Exception failure) {
      throw new IOException("CHAT_ARGS_INVALID", failure);
    }
  }

  private JSONObject withHost(JSONObject args) throws IOException {
    if (hostInstanceId == null || hostInstanceId.isEmpty()) {
      listSessions();
      if (hostInstanceId == null || hostInstanceId.isEmpty())
        throw new IOException("HOST_INSTANCE_REQUIRED");
    }
    put(args, "hostInstanceId", hostInstanceId);
    return args;
  }

  private static List<Message> messages(JSONArray raw) {
    List<Message> result = new ArrayList<>();
    if (raw == null) return result;
    for (int i = 0; i < raw.length(); i++) {
      JSONObject item = raw.optJSONObject(i);
      if (item == null) continue;
      result.add(
          new Message(
              item.optLong("seq", -1),
              item.optLong("time", 0),
              "user".equals(item.optString("role")),
              item.optString("text", ""),
              item.optString("reasoning", "")));
    }
    return result;
  }

  private JSONObject call(String method, JSONObject args) throws IOException {
    if (!current()) throw new IOException("LOCAL_DSH_GENERATION_CHANGED");
    HttpURLConnection connection = null;
    try {
      URI ready = URI.create(authUrl);
      if (!"http".equals(ready.getScheme()) || !"127.0.0.1".equals(ready.getHost()))
        throw new IOException("LOCAL_DSH_ORIGIN_INVALID");
      if (cookie == null) cookie = harness.exchangeDshAuthCookie();
      if (cookie == null || cookie.isBlank() || !current())
        throw new IOException("LOCAL_DSH_AUTH_UNAVAILABLE");
      connection =
          (HttpURLConnection)
              new URI("http", null, "127.0.0.1", ready.getPort(), "/api/dsha-assistant", null, null)
                  .toURL()
                  .openConnection();
      connection.setInstanceFollowRedirects(false);
      connection.setConnectTimeout(4000);
      // chat.wait 会阻塞到调用方给的 timeoutMs，读超时必须更长。
      connection.setReadTimeout(45000);
      connection.setRequestMethod("POST");
      connection.setDoOutput(true);
      connection.setRequestProperty("Content-Type", "application/json");
      connection.setRequestProperty("Cookie", cookie);
      byte[] request =
          new JSONObject().put("method", method).put("args", args).toString()
              .getBytes(StandardCharsets.UTF_8);
      connection.setFixedLengthStreamingMode(request.length);
      try (var output = connection.getOutputStream()) {
        output.write(request);
      }
      int status = connection.getResponseCode();
      if (status == 404) throw new IOException("LOCAL_ASSISTANT_API_UNAVAILABLE");
      if (status == 401 || status == 403) {
        cookie = null;
        throw new IOException("LOCAL_DSH_AUTH_UNAVAILABLE");
      }
      try (var input = status == 200 ? connection.getInputStream() : connection.getErrorStream()) {
        if (input == null) throw new IOException("LOCAL_DSH_EMPTY_RESPONSE");
        var bytes = new ByteArrayOutputStream();
        byte[] block = new byte[8192];
        int count;
        while ((count = input.read(block)) != -1) {
          if (bytes.size() + count > MAX_RESPONSE) throw new IOException("LOCAL_DSH_RESPONSE_TOO_LARGE");
          bytes.write(block, 0, count);
        }
        if (!current()) throw new IOException("LOCAL_DSH_GENERATION_CHANGED");
        JSONObject result = new JSONObject(bytes.toString(StandardCharsets.UTF_8.name()));
        if (status != 200 || !result.optBoolean("ok"))
          throw new IOException(result.optString("code", "LOCAL_DSH_REQUEST_FAILED"));
        return result.getJSONObject("value");
      }
    } catch (IOException failure) {
      throw failure;
    } catch (Exception failure) {
      throw new IOException("LOCAL_DSH_PROTOCOL_ERROR", failure);
    } finally {
      if (connection != null) connection.disconnect();
    }
  }
}
