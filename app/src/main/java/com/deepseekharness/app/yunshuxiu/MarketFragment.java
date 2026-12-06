package com.deepseekharness.app.yunshuxiu;

import android.app.Activity;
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

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.deepseekharness.app.R;
import com.deepseekharness.app.ui.MainActivity;

import java.util.List;

/** 角色市场第一版：内置模板，数据结构与在线市场保持一致。 */
public final class MarketFragment extends Fragment {
  private CharacterStore store;
  private final ActivityResultLauncher<Intent> editor =
      registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
        if (result.getResultCode() == Activity.RESULT_OK
            && getActivity() instanceof MainActivity activity) activity.openCharacters();
      });

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle saved) {
    var context = requireContext();
    store = new CharacterStore(context);
    ScrollView scroll = new ScrollView(context);
    scroll.setFillViewport(true);
    scroll.setBackgroundColor(YunUi.PAGE_BACKGROUND);
    LinearLayout content = YunUi.column(context);
    YunUi.pagePadding(context, content);
    scroll.addView(content, new ScrollView.LayoutParams(-1, -2));

    TextView eyebrow = YunUi.text(context, "MARKET · 角色市场", 11,
        context.getColor(R.color.shell_text_secondary), true);
    eyebrow.setLetterSpacing(0.12f);
    content.addView(eyebrow);
    TextView title = YunUi.text(context, "遇见下一位伙伴", 28,
        context.getColor(R.color.shell_text), true);
    title.setPadding(0, YunUi.dp(context, 6), 0, 0);
    content.addView(title);
    TextView lead = YunUi.text(context, "官方精选角色，一键收入你的角色屋。", 13.5f,
        context.getColor(R.color.shell_text_secondary), false);
    lead.setPadding(0, YunUi.dp(context, 8), 0, YunUi.dp(context, 16));
    content.addView(lead);

    List<CompanionCharacter> templates = MarketTemplates.load(context);
    for (int i = 0; i < templates.size(); i++) content.addView(marketCard(templates.get(i), i));

    content.addView(YunUi.spacer(context, 8));
    TextView online = YunUi.text(context, "在线角色推送正在准备中。当前展示随安装包提供的精选模板；后续可直接更新市场内容，无需重装应用。",
        12, context.getColor(R.color.shell_text_muted), false);
    online.setLineSpacing(YunUi.dp(context, 4), 1f);
    content.addView(online);
    return scroll;
  }

  private View marketCard(CompanionCharacter character, int index) {
    var context = requireContext();
    LinearLayout card = YunUi.column(context);
    card.setBackground(YunUi.card(context));
    card.setPadding(YunUi.dp(context, 18), YunUi.dp(context, 18), YunUi.dp(context, 18), YunUi.dp(context, 16));
    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
    params.bottomMargin = YunUi.dp(context, 14);
    card.setLayoutParams(params);

    LinearLayout top = YunUi.row(context);
    top.addView(YunUi.avatar(context, character, 58, 23));
    LinearLayout names = YunUi.column(context);
    names.setPadding(YunUi.dp(context, 14), 0, 0, 0);
    names.addView(YunUi.text(context, character.name, 20,
        context.getColor(R.color.shell_text), true));
    TextView tagline = YunUi.text(context, character.tagline, 12.5f,
        context.getColor(R.color.shell_text_secondary), false);
    tagline.setPadding(0, YunUi.dp(context, 4), 0, 0);
    names.addView(tagline);
    top.addView(names, new LinearLayout.LayoutParams(0, -2, 1));
    card.addView(top);

    TextView description = YunUi.text(context, character.description, 13.5f,
        context.getColor(R.color.shell_text_secondary), false);
    description.setLineSpacing(YunUi.dp(context, 4), 1f);
    description.setPadding(0, YunUi.dp(context, 13), 0, YunUi.dp(context, 12));
    card.addView(description);

    LinearLayout tags = YunUi.row(context);
    String[] split = character.tags.split("[·,，]");
    for (String tag : split) {
      String value = tag.trim();
      if (value.isEmpty()) continue;
      TextView pill = YunUi.pill(context, value, character.accentColor);
      LinearLayout.LayoutParams pillParams = new LinearLayout.LayoutParams(-2, -2);
      pillParams.rightMargin = YunUi.dp(context, 7);
      tags.addView(pill, pillParams);
    }
    card.addView(tags);

    TextView use = YunUi.text(context, "获取并使用  →", 14, 0xFFFFFFFF, true);
    use.setGravity(Gravity.CENTER);
    use.setBackground(YunUi.round(0xFF1F5B52, 14, context));
    use.setPadding(0, YunUi.dp(context, 12), 0, YunUi.dp(context, 12));
    LinearLayout.LayoutParams useParams = new LinearLayout.LayoutParams(-1, -2);
    useParams.topMargin = YunUi.dp(context, 16);
    use.setLayoutParams(useParams);
    use.setOnClickListener(v -> {
      List<CompanionCharacter> mine = store.all();
      for (CompanionCharacter existing : mine) {
        if (character.marketId != null && character.marketId.equals(existing.marketId)) {
          store.select(existing.id);
          Toast.makeText(context, com.deepseekharness.app.util.UiText.format("「%s」已经在你的角色屋，已切换", character.name), Toast.LENGTH_SHORT).show();
          if (getActivity() instanceof MainActivity activity) activity.openCharacters();
          return;
        }
      }
      character.id = null;
      store.save(character);
      Toast.makeText(context, com.deepseekharness.app.util.UiText.format("已获取「%s」", character.name), Toast.LENGTH_SHORT).show();
      if (getActivity() instanceof MainActivity activity) activity.openCharacters();
    });
    card.addView(use);
    return card;
  }
}
