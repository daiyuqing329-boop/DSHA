package com.deepseekharness.app.yunshuxiu;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.deepseekharness.app.R;
import com.deepseekharness.app.core.HarnessController;
import com.deepseekharness.app.ui.WebPreviewActivity;

/** 云舒袖聊天首页：角色门面 + 真实运行状态；会话与识图由 DSH Web 容器承载。 */
public final class ChatFragment extends Fragment {
  public static final String ARG_AUTO_OPEN = "auto-open-first-run";
  private boolean autoOpened;
  private HarnessController controller;
  private CharacterStore store;
  private TextView status;
  private TextView open;
  private TextView detail;
  private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
  private final Runnable tick = new Runnable() {
    @Override public void run() {
      refresh();
      if (isResumed()) handler.postDelayed(this, 1500);
    }
  };

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle saved) {
    var context = requireContext();
    controller = HarnessController.get(context);
    store = new CharacterStore(context);
    ScrollView scroll = new ScrollView(context);
    scroll.setFillViewport(true);
    scroll.setBackgroundColor(context.getColor(R.color.shell_bg));
    LinearLayout content = YunUi.column(context);
    YunUi.pagePadding(context, content);
    scroll.addView(content, new ScrollView.LayoutParams(-1, -2));

    LinearLayout top = YunUi.row(context);
    TextView brand = YunUi.text(context, "云舒袖", 13,
        context.getColor(R.color.shell_text_secondary), true);
    brand.setLetterSpacing(0.16f);
    top.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
    TextView companion = YunUi.text(context, "伙伴小屋", 12.5f,
        context.getColor(R.color.shell_text_secondary), true);
    companion.setOnClickListener(v -> Toast.makeText(context, com.deepseekharness.app.util.UiText.text("伙伴小屋将在第二阶段开放，届时可配置 Live2D 形象与互动"), Toast.LENGTH_LONG).show());
    top.addView(companion);
    content.addView(top);
    content.addView(YunUi.spacer(context, 24));

    LinearLayout portrait = YunUi.column(context);
    portrait.setGravity(Gravity.CENTER);
    TextView mark = YunUi.text(context, "舒", 42, 0xFFF4ECD8, true);
    mark.setGravity(Gravity.CENTER);
    mark.setBackgroundResource(R.drawable.bg_yunshuxiu_hero);
    LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(YunUi.dp(context, 116), YunUi.dp(context, 116));
    markParams.gravity = Gravity.CENTER_HORIZONTAL;
    mark.setLayoutParams(markParams);
    portrait.addView(mark);
    content.addView(portrait);
    content.addView(YunUi.spacer(context, 18));

    TextView name = YunUi.text(context, "", 28, context.getColor(R.color.shell_text), true);
    name.setGravity(Gravity.CENTER);
    name.setTag("name");
    content.addView(name);
    TextView tagline = YunUi.text(context, "", 13.5f,
        context.getColor(R.color.shell_text_secondary), false);
    tagline.setGravity(Gravity.CENTER);
    tagline.setPadding(0, YunUi.dp(context, 6), 0, 0);
    tagline.setTag("tagline");
    content.addView(tagline);
    content.addView(YunUi.spacer(context, 20));

    LinearLayout bubble = YunUi.column(context);
    bubble.setBackground(YunUi.card(context));
    bubble.setPadding(YunUi.dp(context, 18), YunUi.dp(context, 16), YunUi.dp(context, 18), YunUi.dp(context, 16));
    TextView greeting = YunUi.text(context, "", 15,
        context.getColor(R.color.shell_text), false);
    greeting.setLineSpacing(YunUi.dp(context, 5), 1.05f);
    greeting.setTag("greeting");
    bubble.addView(greeting);
    content.addView(bubble);
    content.addView(YunUi.spacer(context, 18));

    status = YunUi.text(context, "正在检查聊天服务…", 12,
        context.getColor(R.color.shell_text_secondary), false);
    status.setGravity(Gravity.CENTER);
    content.addView(status);
    content.addView(YunUi.spacer(context, 8));

    open = YunUi.text(context, "准备中…", 16, 0xFFFFFFFF, true);
    open.setGravity(Gravity.CENTER);
    open.setClickable(true);
    open.setFocusable(true);
    open.setBackgroundResource(R.drawable.bg_yunshuxiu_button);
    open.setPadding(0, YunUi.dp(context, 16), 0, YunUi.dp(context, 16));
    open.setOnClickListener(v -> {
      if (!controller.getWebAuthUrl().isEmpty()) openChat();
      else if (!controller.isStarting()) {
        com.deepseekharness.app.ui.FirstRunWebStart.enqueueVisible(
            requireActivity(), false, false,
            message -> Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show());
        Toast.makeText(requireContext(), com.deepseekharness.app.util.UiText.text("正在启动聊天服务…"), Toast.LENGTH_SHORT).show();
      }
    });
    content.addView(open, new LinearLayout.LayoutParams(-1, -2));

    detail = YunUi.text(context, "", 12.5f,
        context.getColor(R.color.shell_text_secondary), false);
    detail.setGravity(Gravity.CENTER);
    detail.setPadding(YunUi.dp(context, 12), YunUi.dp(context, 10), YunUi.dp(context, 12), 0);
    content.addView(detail);

    LinearLayout abilities = YunUi.row(context);
    abilities.setGravity(Gravity.CENTER);
    abilities.setPadding(0, YunUi.dp(context, 22), 0, 0);
    TextView image = ability("识图聊天", "选择图片，和伙伴一起看");
    image.setOnClickListener(v -> openChat());
    abilities.addView(image);
    TextView voice = ability("语音 · 预留", "下一阶段接入");
    voice.setOnClickListener(v -> Toast.makeText(context, com.deepseekharness.app.util.UiText.text("语音对话已预留，将在后续版本开放"), Toast.LENGTH_SHORT).show());
    LinearLayout.LayoutParams voiceParams = new LinearLayout.LayoutParams(-2, -2);
    voiceParams.leftMargin = YunUi.dp(context, 10);
    abilities.addView(voice, voiceParams);
    content.addView(abilities);
    return scroll;
  }

  private TextView ability(String title, String subtitle) {
    var context = requireContext();
    TextView view = YunUi.text(context, title + "\n" + subtitle, 11.5f,
        context.getColor(R.color.shell_text_secondary), false);
    view.setLineSpacing(YunUi.dp(context, 4), 1f);
    view.setGravity(Gravity.CENTER);
    view.setPadding(YunUi.dp(context, 14), YunUi.dp(context, 10), YunUi.dp(context, 14), YunUi.dp(context, 10));
    view.setBackground(YunUi.round(0x143D7466, 15, context));
    return view;
  }

  private void openChat() {
    String url = controller.getWebAuthUrl();
    if (url.isEmpty()) {
      Toast.makeText(requireContext(), com.deepseekharness.app.util.UiText.text("聊天服务还在准备，请稍等片刻"), Toast.LENGTH_SHORT).show();
      return;
    }
    startActivity(WebPreviewActivity.intent(requireContext(), url, null));
  }

  private void refresh() {
    if (!isAdded() || getView() == null) return;
    CompanionCharacter character = store.active();
    View root = getView();
    TextView name = root.findViewWithTag("name");
    TextView tagline = root.findViewWithTag("tagline");
    TextView greeting = root.findViewWithTag("greeting");
    if (name != null) name.setText(character.name);
    if (tagline != null) tagline.setText(character.tagline);
    if (greeting != null)
      greeting.setText(character.greeting.isEmpty() ? "我在这里，想聊点什么都可以。" : character.greeting);
    boolean ready = !controller.getWebAuthUrl().isEmpty();
    boolean starting = controller.isStarting() || controller.isRestoringWebSession();
    open.setEnabled(!starting);
    open.setAlpha(starting ? 0.62f : 1f);
    open.setText(ready ? "进入对话" : starting ? "正在准备聊天…" : "启动聊天服务");
    status.setText(ready ? "服务已连接 · 支持文字与图片" : starting ? "首次准备需要一些时间，请保持应用在前台" : "聊天服务尚未启动，点下方按钮即可启动");
    detail.setText(ready ? "当前角色：" + character.name : "");
    if (ready && !autoOpened && getArguments() != null && getArguments().getBoolean(ARG_AUTO_OPEN)) {
      autoOpened = true;
      openChat();
    }
  }

  @Override public void onResume() {
    super.onResume();
    store.publishRuntime();
    handler.post(tick);
  }

  @Override public void onPause() {
    handler.removeCallbacks(tick);
    super.onPause();
  }

  @Override public void onDestroyView() {
    handler.removeCallbacks(tick);
    super.onDestroyView();
  }
}
