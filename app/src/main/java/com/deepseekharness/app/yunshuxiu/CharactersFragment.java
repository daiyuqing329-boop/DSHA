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

/** 角色：当前伙伴、我的角色、创建与编辑。 */
public final class CharactersFragment extends Fragment {
  private CharacterStore store;
  private LinearLayout list;
  private final ActivityResultLauncher<Intent> editor =
      registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
        if (result.getResultCode() == Activity.RESULT_OK) render();
      });

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle saved) {
    store = new CharacterStore(requireContext());
    ScrollView scroll = new ScrollView(requireContext());
    scroll.setFillViewport(true);
    scroll.setBackgroundColor(YunUi.PAGE_BACKGROUND);
    list = YunUi.column(requireContext());
    YunUi.pagePadding(requireContext(), list);
    scroll.addView(list, new ScrollView.LayoutParams(-1, -2));
    render();
    return scroll;
  }

  @Override
  public void onResume() {
    super.onResume();
    if (list != null) render();
  }

  private void render() {
    if (!isAdded() || list == null) return;
    list.removeAllViews();
    var context = requireContext();
    TextView eyebrow = YunUi.text(context, "角色 · ROLEPLAY", 11,
        context.getColor(R.color.shell_text_secondary), true);
    eyebrow.setLetterSpacing(0.12f);
    list.addView(eyebrow);
    TextView title = YunUi.text(context, "选择你的伙伴", 28,
        context.getColor(R.color.shell_text), true);
    title.setPadding(0, YunUi.dp(context, 6), 0, 0);
    list.addView(title);
    list.addView(YunUi.spacer(context, 16));

    List<CompanionCharacter> characters = store.all();
    CompanionCharacter active = store.active();
    list.addView(activeHero(active));
    list.addView(YunUi.spacer(context, 22));

    LinearLayout heading = YunUi.row(context);
    TextView mine = YunUi.text(context, "我的角色", 17,
        context.getColor(R.color.shell_text), true);
    heading.addView(mine, new LinearLayout.LayoutParams(0, -2, 1));
    TextView create = YunUi.text(context, "+ 新建", 14, active.accentColor, true);
    create.setPadding(YunUi.dp(context, 10), YunUi.dp(context, 8), 0, YunUi.dp(context, 8));
    create.setOnClickListener(v -> editor.launch(CharacterEditorActivity.edit(context, null)));
    heading.addView(create);
    list.addView(heading);
    list.addView(YunUi.spacer(context, 8));

    for (CompanionCharacter character : characters) list.addView(characterRow(character));

    list.addView(YunUi.spacer(context, 14));
    TextView full = YunUi.text(context,
        store.fullProfile() ? "已启用完整设定：场景与开场白会参与角色扮演" : "当前为简化设定：只使用角色人设",
        12, context.getColor(R.color.shell_text_secondary), false);
    full.setLineSpacing(YunUi.dp(context, 3), 1f);
    list.addView(full);
    TextView toggle = YunUi.text(context,
        store.fullProfile() ? "切换为简化模式" : "切换为完整模式", 13, active.accentColor, true);
    toggle.setPadding(0, YunUi.dp(context, 10), 0, YunUi.dp(context, 10));
    toggle.setOnClickListener(v -> {
      store.setFullProfile(!store.fullProfile());
      render();
    });
    list.addView(toggle);
  }

  private View activeHero(CompanionCharacter character) {
    var context = requireContext();
    LinearLayout hero = YunUi.column(context);
    hero.setBackgroundResource(R.drawable.bg_yunshuxiu_hero);
    hero.setPadding(YunUi.dp(context, 22), YunUi.dp(context, 22), YunUi.dp(context, 22), YunUi.dp(context, 20));
    LinearLayout top = YunUi.row(context);
    top.addView(YunUi.avatar(context, character, 68, 27));
    LinearLayout names = YunUi.column(context);
    names.setPadding(YunUi.dp(context, 16), 0, 0, 0);
    names.addView(YunUi.text(context, character.name, 24, 0xFFFFFFFF, true));
    TextView tagline = YunUi.text(context, character.tagline, 13, 0xCCFFFFFF, false);
    tagline.setPadding(0, YunUi.dp(context, 5), 0, 0);
    names.addView(tagline);
    top.addView(names);
    hero.addView(top);
    if (!character.description.isEmpty()) {
      TextView description = YunUi.text(context, character.description, 14, 0xE6FFFFFF, false);
      description.setLineSpacing(YunUi.dp(context, 4), 1f);
      description.setPadding(0, YunUi.dp(context, 16), 0, 0);
      hero.addView(description);
    }
    LinearLayout actions = YunUi.row(context);
    actions.setPadding(0, YunUi.dp(context, 18), 0, 0);
    TextView chat = heroButton("开始聊天", true, v -> {
      if (getActivity() instanceof MainActivity activity) activity.openCompanionChat();
    });
    actions.addView(chat, new LinearLayout.LayoutParams(0, YunUi.dp(context, 44), 1));
    TextView edit = heroButton("编辑设定", false, v ->
        editor.launch(CharacterEditorActivity.edit(context, character.id)));
    LinearLayout.LayoutParams editParams = new LinearLayout.LayoutParams(0, YunUi.dp(context, 44), 1);
    editParams.setMargins(YunUi.dp(context, 10), 0, 0, 0);
    actions.addView(edit, editParams);
    hero.addView(actions);
    return hero;
  }

  private TextView heroButton(String value, boolean solid, View.OnClickListener listener) {
    var context = requireContext();
    TextView button = YunUi.text(context, value, 14,
        solid ? 0xFF173B42 : 0xFFFFFFFF, true);
    button.setGravity(Gravity.CENTER);
    button.setClickable(true);
    button.setOnClickListener(listener);
    button.setBackground(YunUi.round(solid ? 0xFFF4ECD8 : 0x22FFFFFF, 15, context));
    return button;
  }

  private View characterRow(CompanionCharacter character) {
    var context = requireContext();
    LinearLayout row = YunUi.row(context);
    row.setBackground(YunUi.card(context));
    row.setPadding(YunUi.dp(context, 14), YunUi.dp(context, 13), YunUi.dp(context, 14), YunUi.dp(context, 13));
    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
    params.bottomMargin = YunUi.dp(context, 10);
    row.setLayoutParams(params);
    row.addView(YunUi.avatar(context, character, 48, 19));
    LinearLayout texts = YunUi.column(context);
    texts.setPadding(YunUi.dp(context, 13), 0, YunUi.dp(context, 8), 0);
    texts.addView(YunUi.text(context, character.name, 16,
        context.getColor(R.color.shell_text), true));
    String subtitle = character.tagline.isEmpty() ? "点击切换为当前角色" : character.tagline;
    TextView description = YunUi.text(context, subtitle, 12.5f,
        context.getColor(R.color.shell_text_secondary), false);
    description.setPadding(0, YunUi.dp(context, 4), 0, 0);
    description.setMaxLines(1);
    texts.addView(description);
    row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));
    boolean active = character.id.equals(store.active().id);
    TextView state = YunUi.text(context, active ? "使用中" : "切换", 12.5f,
        active ? character.accentColor : context.getColor(R.color.shell_text_secondary), true);
    state.setPadding(YunUi.dp(context, 8), YunUi.dp(context, 8), 0, YunUi.dp(context, 8));
    row.addView(state);
    row.setOnClickListener(v -> {
      if (character.id.equals(store.active().id)) {
        if (getActivity() instanceof MainActivity activity) activity.openCompanionChat();
        return;
      }
      store.select(character.id);
      Toast.makeText(context, com.deepseekharness.app.util.UiText.format("已切换为「%s」", character.name), Toast.LENGTH_SHORT).show();
      render();
    });
    row.setOnLongClickListener(v -> {
      if (character.id.equals("yunshuxiu-original")) return true;
      new androidx.appcompat.app.AlertDialog.Builder(context)
          .setTitle(com.deepseekharness.app.util.UiText.text("删除角色"))
          .setMessage(com.deepseekharness.app.util.UiText.format("确定删除「%s」吗？已有聊天记录不会被删除。", character.name))
          .setNegativeButton(com.deepseekharness.app.util.UiText.text("取消"), null)
          .setPositiveButton(com.deepseekharness.app.util.UiText.text("删除"), (dialog, which) -> {
            store.delete(character.id);
            render();
          }).show();
      return true;
    });
    return row;
  }
}
