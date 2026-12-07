package com.deepseekharness.app.yunshuxiu;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.deepseekharness.app.R;
import com.deepseekharness.app.util.UiText;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 云舒袖原生聊天页：只用本机 Host 会话接口，不启动网页容器。 */
public final class ChatActivity extends Activity {
  private final Handler main = new Handler(Looper.getMainLooper());
  private final ExecutorService worker = Executors.newSingleThreadExecutor();
  private final List<YunChatClient.Message> rows = new ArrayList<>();
  private final Adapter adapter = new Adapter();

  private CharacterStore store;
  private YunChatClient client;
  private String sessionId;
  private ListView list;
  private EditText input;
  private TextView send;
  private TextView status;
  private TextView error;
  private long cursor = -1;
  private boolean sending;
  private boolean polling;
  private boolean finished;

  public static Intent intent(Context context) {
    return new Intent(context, ChatActivity.class);
  }

  @Override
  protected void onCreate(@Nullable Bundle saved) {
    super.onCreate(saved);
    setContentView(R.layout.activity_yun_chat);
    store = new CharacterStore(this);
    list = findViewById(R.id.yun_chat_list);
    input = findViewById(R.id.yun_chat_input);
    send = findViewById(R.id.yun_chat_send);
    status = findViewById(R.id.yun_chat_status);
    error = findViewById(R.id.yun_chat_error);
    list.setAdapter(adapter);

    CompanionCharacter character = store.active();
    ((TextView) findViewById(R.id.yun_chat_name)).setText(character.name);
    String mark = character.name.isEmpty() ? "舒" : character.name.substring(0, 1);
    ((TextView) findViewById(R.id.yun_chat_avatar)).setText(mark);

    send.setOnClickListener(v -> submit());
    input.setOnEditorActionListener(
        (v, actionId, event) -> {
          if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEND) {
            submit();
            return true;
          }
          return false;
        });
    input.setHint(UiText.choose("说点什么…", "Say something…"));
    send.setText(UiText.choose("发送", "Send"));
    status.setText(UiText.choose("正在连接聊天服务…", "Connecting to the chat service…"));
    start();
  }

  private void start() {
    worker.execute(
        () -> {
          try {
            YunChatClient opened = new YunChatClient(this);
            String id = opened.createSession();
            List<YunChatClient.Message> history = new ArrayList<>();
            long latest = -1;
            try {
              YunChatClient.Page page = opened.events(id, null, null, 60);
              history.addAll(page.messages());
              latest = page.cursor();
            } catch (Exception ignored) {
              // 新会话通常没有历史；失败不影响开聊。
            }
            List<YunChatClient.Message> opened2 = history;
            long cursorValue = latest;
            main.post(
                () -> {
                  client = opened;
                  sessionId = id;
                  cursor = cursorValue;
                  rows.clear();
                  rows.addAll(opened2);
                  adapter.notifyDataSetChanged();
                  showError(null);
                  if (rows.isEmpty()) {
                    CompanionCharacter character = store.active();
                    if (!character.greeting.isEmpty())
                      rows.add(new YunChatClient.Message(-1, 0, false, character.greeting, ""));
                    adapter.notifyDataSetChanged();
                  }
                  setStatus(false);
                  scrollToEnd();
                });
          } catch (Exception failure) {
            main.post(
                () -> {
                  showError(UiText.choose("聊天服务还没准备好，请返回首页稍等片刻再试。", "The chat service is not ready yet. Go back and try again shortly."));
                  status.setText(UiText.choose("聊天服务还没准备好，请返回首页稍等片刻再试。", "The chat service is not ready yet. Go back and try again shortly."));
                });
          }
        });
  }

  private void submit() {
    String text = input.getText().toString().trim();
    if (text.isEmpty() || sending || client == null || sessionId == null) return;
    sending = true;
    send.setAlpha(0.5f);
    input.setText("");
    rows.add(new YunChatClient.Message(-1, System.currentTimeMillis(), true, text, ""));
    adapter.notifyDataSetChanged();
    scrollToEnd();
    setStatus(true);
    YunChatClient active = client;
    String id = sessionId;
    worker.execute(
        () -> {
          try {
            active.send(id, text);
            main.post(
                () -> {
                  sending = false;
                  send.setAlpha(1f);
                  showError(null);
                  poll(active, id);
                });
          } catch (Exception failure) {
            main.post(
                () -> {
                  sending = false;
                  send.setAlpha(1f);
                  setStatus(false);
                  showError(UiText.choose("消息没发出去，请再试一次。", "The message was not sent. Please try again."));
                });
          }
        });
  }

  /** 用 Host 的 wait 原语轮询：它自己阻塞到本轮停止或超时，不做忙等。 */
  private void poll(YunChatClient active, String id) {
    if (polling || finished) return;
    polling = true;
    worker.execute(
        () -> {
          while (!finished) {
            try {
              YunChatClient.Wait waited = active.wait(id, 25000, cursor, 20);
              main.post(() -> apply(waited));
              if (!"timeout".equals(waited.reason()) || !waited.running()) break;
            } catch (Exception failure) {
              main.post(
                  () -> {
                    showError(UiText.choose("消息没发出去，请再试一次。", "The message was not sent. Please try again."));
                    setStatus(false);
                  });
              break;
            }
          }
          polling = false;
          main.post(() -> setStatus(false));
        });
  }

  private void apply(YunChatClient.Wait waited) {
    if (waited.cursor() >= 0) cursor = Math.max(cursor, waited.cursor());
    boolean changed = false;
    for (YunChatClient.Message message : waited.messages()) {
      if (message.seq() >= 0 && contains(message.seq())) continue;
      rows.add(message);
      changed = true;
    }
    if (changed) {
      adapter.notifyDataSetChanged();
      scrollToEnd();
    }
    setStatus(waited.running());
  }

  private boolean contains(long seq) {
    for (YunChatClient.Message row : rows) if (row.seq() == seq) return true;
    return false;
  }

  private void setStatus(boolean busy) {
    status.setText(
        busy ? UiText.choose("正在回复…", "Replying…") : UiText.choose("在线", "Online"));
  }

  private void showError(@Nullable String message) {
    error.setVisibility(message == null ? View.GONE : View.VISIBLE);
    if (message != null) error.setText(message);
  }

  private void scrollToEnd() {
    list.post(() -> list.setSelection(adapter.getCount() - 1));
  }

  @Override
  protected void onDestroy() {
    finished = true;
    worker.shutdownNow();
    super.onDestroy();
  }

  /** 气泡列表。动作/旁白（*...*）与台词用两种字体区分。 */
  private final class Adapter extends BaseAdapter {
    @Override
    public int getCount() {
      return rows.size();
    }

    @Override
    public int getItemViewType(int position) {
      return rows.get(position).fromUser() ? 1 : 0;
    }

    @Override
    public int getViewTypeCount() {
      return 2;
    }

    @Override
    public Object getItem(int position) {
      return rows.get(position);
    }

    @Override
    public long getItemId(int position) {
      return Math.max(rows.get(position).seq(), position);
    }

    @Override
    public View getView(int position, View convert, ViewGroup parent) {
      boolean mine = rows.get(position).fromUser();
      View view =
          convert != null
              ? convert
              : LayoutInflater.from(parent.getContext())
                  .inflate(mine ? R.layout.item_yun_chat_user : R.layout.item_yun_chat_peer, parent, false);
      TextView text = view.findViewById(R.id.yun_bubble_text);
      String body = rows.get(position).text();
      if (mine) {
        text.setText(body);
        return view;
      }
      TextView narration = view.findViewById(R.id.yun_bubble_narration);
      java.util.List<String> actions = new ArrayList<>();
      String speech = stripActions(body, actions);
      String joined = String.join("\n", actions).trim();
      narration.setVisibility(joined.isEmpty() ? View.GONE : View.VISIBLE);
      narration.setText(joined);
      text.setText(speech);
      text.setVisibility(speech.isEmpty() ? View.GONE : View.VISIBLE);
      return view;
    }
  }

  /** 把 *...* 段落拆成旁白，返回台词部分。 */
  private static String stripActions(String body, List<String> actions) {
    StringBuilder speech = new StringBuilder();
    int index = 0;
    while (index < body.length()) {
      int open = body.indexOf('*', index);
      if (open < 0) {
        speech.append(body, index, body.length());
        break;
      }
      int close = body.indexOf('*', open + 1);
      if (close < 0) {
        speech.append(body, index, body.length());
        break;
      }
      speech.append(body, index, open);
      String action = body.substring(open + 1, close).trim();
      if (!action.isEmpty()) actions.add(action);
      index = close + 1;
    }
    return speech.toString().trim();
  }
}
