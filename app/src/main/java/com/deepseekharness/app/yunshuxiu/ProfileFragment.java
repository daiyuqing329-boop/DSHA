package com.deepseekharness.app.yunshuxiu;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.deepseekharness.app.R;
import com.deepseekharness.app.ui.AboutDialog;
import com.deepseekharness.app.ui.ConfigFragment;
import com.deepseekharness.app.ui.EnvironmentRecoveryFragment;
import com.deepseekharness.app.ui.FileTransfersActivity;
import com.deepseekharness.app.ui.PluginFragment;
import com.deepseekharness.app.ui.SettingsFragment;
import com.deepseekharness.app.ui.ThemeActivity;

/** 我的：账号与用量入口预留，模型、插件和运行设置集中在此。 */
public final class ProfileFragment extends Fragment {
  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle saved) {
    var context = requireContext();
    ScrollView scroll = new ScrollView(context);
    scroll.setFillViewport(true);
    scroll.setBackgroundColor(context.getColor(R.color.shell_bg));
    LinearLayout content = YunUi.column(context);
    YunUi.pagePadding(context, content);
    scroll.addView(content, new ScrollView.LayoutParams(-1, -2));

    TextView eyebrow = YunUi.text(context, "MY · 我的", 11,
        context.getColor(R.color.shell_text_secondary), true);
    eyebrow.setLetterSpacing(0.12f);
    content.addView(eyebrow);
    TextView title = YunUi.text(context, "云舒袖", 28, context.getColor(R.color.shell_text), true);
    title.setPadding(0, YunUi.dp(context, 6), 0, YunUi.dp(context, 16));
    content.addView(title);

    LinearLayout account = YunUi.column(context);
    account.setBackgroundResource(R.drawable.bg_yunshuxiu_hero);
    account.setPadding(YunUi.dp(context, 20), YunUi.dp(context, 20), YunUi.dp(context, 20), YunUi.dp(context, 18));
    content.addView(account);
    TextView accountTitle = YunUi.text(context, "账号与额度", 19, 0xFFFFFFFF, true);
    account.addView(accountTitle);
    TextView accountHint = YunUi.text(context,
        "测试期使用内置 OFM 免费模型。正式版将接入账号、用量查询与额度管理。",
        13, 0xD9FFFFFF, false);
    accountHint.setLineSpacing(YunUi.dp(context, 4), 1f);
    accountHint.setPadding(0, YunUi.dp(context, 8), 0, 0);
    account.addView(accountHint);
    TextView reserved = YunUi.text(context, "账号服务尚未开放", 12, 0xB3FFFFFF, true);
    reserved.setPadding(0, YunUi.dp(context, 14), 0, 0);
    account.addView(reserved);

    content.addView(YunUi.spacer(context, 20));
    sectionLabel(content, "对话与个性化");
    group(content)
        .row("模型与 API", "OFM 网关、模型和自定义 Key", v -> open(new ConfigFragment()))
        .divider()
        .row("主题与外观", "云舒袖配色、深浅色与语言", v -> ThemeActivity.open(context));

    content.addView(YunUi.spacer(context, 18));
    sectionLabel(content, "扩展能力");
    group(content)
        .row("插件管理", "已安装插件、purge 与插件市场", v -> open(new PluginFragment()));

    content.addView(YunUi.spacer(context, 18));
    sectionLabel(content, "应用与运行");
    group(content)
        .row("通用设置", "后台、通知、更新与数据备份", v -> open(new SettingsFragment()))
        .divider()
        .row("运行环境", "部署状态、修复与诊断", v -> open(new EnvironmentRecoveryFragment()))
        .divider()
        .row("下载与传输", "查看图片和文件传输记录", v -> FileTransfersActivity.open(requireContext()))
        .divider()
        .row("关于云舒袖", "出品方与版本信息", v -> AboutDialog.show(requireActivity()));

    TextView footer = YunUi.text(context, "泓枝昭网络科技工作室 · 出品", 12,
        context.getColor(R.color.shell_text_muted), false);
    footer.setGravity(Gravity.CENTER);
    footer.setPadding(0, YunUi.dp(context, 24), 0, 0);
    content.addView(footer);
    return scroll;
  }

  private void open(Fragment fragment) {
    getParentFragmentManager().beginTransaction()
        .setCustomAnimations(
            R.anim.page_enter, R.anim.page_exit,
            R.anim.page_enter, R.anim.page_exit)
        .replace(R.id.fragment_container, fragment)
        .addToBackStack("yunshuxiu-profile")
        .commit();
  }

  private void sectionLabel(LinearLayout content, String value) {
    TextView label = YunUi.text(requireContext(), value, 12,
        requireContext().getColor(R.color.shell_text_secondary), true);
    label.setPadding(YunUi.dp(requireContext(), 4), 0, 0, YunUi.dp(requireContext(), 8));
    content.addView(label);
  }

  private Group group(LinearLayout content) {
    LinearLayout group = YunUi.column(requireContext());
    group.setBackground(YunUi.card(requireContext()));
    content.addView(group);
    return new Group(group);
  }

  private final class Group {
    private final LinearLayout layout;

    Group(LinearLayout layout) {
      this.layout = layout;
    }

    Group row(String title, String subtitle, View.OnClickListener listener) {
      var context = requireContext();
      LinearLayout row = YunUi.row(context);
      row.setPadding(YunUi.dp(context, 17), YunUi.dp(context, 14), YunUi.dp(context, 15), YunUi.dp(context, 14));
      row.setClickable(true);
      row.setFocusable(true);
      row.setOnClickListener(listener);
      LinearLayout texts = YunUi.column(context);
      texts.addView(YunUi.text(context, title, 15, context.getColor(R.color.shell_text), true));
      if (subtitle != null && !subtitle.isEmpty()) {
        TextView detail = YunUi.text(context, subtitle, 12,
            context.getColor(R.color.shell_text_secondary), false);
        detail.setPadding(0, YunUi.dp(context, 4), 0, 0);
        texts.addView(detail);
      }
      row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));
      TextView chevron = YunUi.text(context, "›", 24,
          context.getColor(R.color.shell_text_muted), false);
      row.addView(chevron);
      layout.addView(row);
      return this;
    }

    Group divider() {
      View line = new View(requireContext());
      line.setBackgroundColor(requireContext().getColor(R.color.shell_line));
      LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, 1);
      params.leftMargin = YunUi.dp(requireContext(), 17);
      line.setLayoutParams(params);
      layout.addView(line);
      return this;
    }
  }
}
