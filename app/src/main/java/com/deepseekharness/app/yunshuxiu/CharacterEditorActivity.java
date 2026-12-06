package com.deepseekharness.app.yunshuxiu;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.deepseekharness.app.ui.PressFeedback;
import com.deepseekharness.app.util.UiText;

/** 简化 / 全量角色编辑。全量模式提供人设、场景和开场白。 */
public final class CharacterEditorActivity extends AppCompatActivity {
  private static final String EXTRA_ID = "character-id";
  private static final String EXTRA_MARKET_JSON = "market-json";

  private CharacterStore store;
  private CompanionCharacter character;
  private EditText name;
  private EditText tagline;
  private EditText persona;
  private EditText greeting;
  private EditText scenario;
  private View fullFields;

  public static Intent edit(Context context, String id) {
    return new Intent(context, CharacterEditorActivity.class).putExtra(EXTRA_ID, id);
  }

  public static Intent createFromMarket(Context context, String json) {
    return new Intent(context, CharacterEditorActivity.class).putExtra(EXTRA_MARKET_JSON, json);
  }

  @Override
  protected void onCreate(@Nullable Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    store = new CharacterStore(this);
    String marketJson = getIntent().getStringExtra(EXTRA_MARKET_JSON);
    try {
      if (marketJson != null) {
        character = CompanionCharacter.fromJson(new org.json.JSONObject(marketJson));
        character.id = null;
      } else {
        String id = getIntent().getStringExtra(EXTRA_ID);
        character = null;
        if (id != null) for (CompanionCharacter item : store.all()) if (item.id.equals(id)) character = item;
        if (character == null) character = new CompanionCharacter();
      }
    } catch (Exception ignored) {
      character = new CompanionCharacter();
    }
    if (character.tagline == null) character.tagline = "";
    if (character.description == null) character.description = "";
    if (character.persona == null) character.persona = "";
    if (character.greeting == null) character.greeting = "";
    if (character.scenario == null) character.scenario = "";
    if (character.tags == null) character.tags = "";

    int pad = dp(20);
    LinearLayout root = vertical();
    root.setPadding(pad, dp(18), pad, dp(28));
    ScrollView scroll = new ScrollView(this);
    scroll.setFillViewport(true);
    scroll.setBackgroundColor(color(com.deepseekharness.app.R.color.shell_bg));
    scroll.addView(root, new ScrollView.LayoutParams(-1, -2));

    TextView back = text("‹ 返回", 15, true);
    back.setTextColor(color(com.deepseekharness.app.R.color.shell_text_secondary));
    back.setClickable(true);
    back.setFocusable(true);
    back.setPadding(0, 0, dp(12), dp(10));
    back.setOnClickListener(v -> finish());
    root.addView(back);
    TextView title = text(character.id == null && marketJson == null ? "创造一个角色" : "确认角色设定", 26, true);
    title.setTextColor(color(com.deepseekharness.app.R.color.shell_text));
    root.addView(title);
    root.addView(hint("先写清楚TA是谁、如何说话；其余可以稍后再补。"));

    name = input("角色名字", character.name, false, 40);
    tagline = input("一句话标签（可选）", character.tagline, false, 80);
    persona = input("角色设定 / 人设", character.persona, true, 20000);
    greeting = input("开场白（可选）", character.greeting, true, 4000);
    scenario = input("场景与关系（可选）", character.scenario, true, 8000);

    root.addView(label("名字"));
    root.addView(name);
    root.addView(label("一句话介绍"));
    root.addView(tagline);
    root.addView(label("人设"));
    root.addView(persona);

    fullFields = vertical();
    fullFields.addView(label("开场白"));
    fullFields.addView(greeting);
    fullFields.addView(label("场景与关系"));
    fullFields.addView(scenario);
    root.addView(fullFields);
    fullFields.setVisibility(store.fullProfile() ? View.VISIBLE : View.GONE);

    TextView expand = action("展开完整设定", v -> {
      boolean show = fullFields.getVisibility() != View.VISIBLE;
      fullFields.setVisibility(show ? View.VISIBLE : View.GONE);
      ((TextView) v).setText(show ? "收起完整设定" : "展开完整设定");
    });
    root.addView(expand);

    TextView save = primary("保存并使用", v -> save());
    LinearLayout.LayoutParams saveParams = new LinearLayout.LayoutParams(-1, dp(54));
    saveParams.topMargin = dp(22);
    root.addView(save, saveParams);
    TextView cancel = secondary("取消", v -> finish());
    root.addView(cancel);
    setContentView(scroll);
    PressFeedback.attachButtons(scroll);
  }

  private void save() {
    String requiredName = name.getText().toString().trim();
    String requiredPersona = persona.getText().toString().trim();
    if (requiredName.isEmpty()) {
      Toast.makeText(this, UiText.text("给角色起个名字吧"), Toast.LENGTH_SHORT).show();
      name.requestFocus();
      return;
    }
    if (requiredPersona.isEmpty()) {
      Toast.makeText(this, UiText.text("至少填写一段角色设定"), Toast.LENGTH_SHORT).show();
      persona.requestFocus();
      return;
    }
    character.name = requiredName;
    character.tagline = tagline.getText().toString().trim();
    character.persona = requiredPersona;
    character.greeting = greeting.getText().toString().trim();
    character.scenario = scenario.getText().toString().trim();
    if (character.description == null || character.description.isEmpty())
      character.description = character.tagline;
    store.save(character);
    Toast.makeText(this, UiText.format("已保存，正在使用「%s」", character.name), Toast.LENGTH_SHORT).show();
    setResult(Activity.RESULT_OK);
    finish();
  }

  private EditText input(String hint, String value, boolean multiline, int maxLength) {
    EditText field = new EditText(this);
    field.setHint(hint);
    field.setText(value == null ? "" : value);
    field.setTextSize(15);
    field.setTextColor(color(com.deepseekharness.app.R.color.shell_text));
    field.setHintTextColor(color(com.deepseekharness.app.R.color.shell_text_muted));
    field.setBackgroundResource(com.deepseekharness.app.R.drawable.bg_yunshuxiu_card);
    field.setPadding(dp(16), dp(13), dp(16), dp(13));
    if (multiline) {
      field.setMinLines(4);
      field.setGravity(Gravity.TOP | Gravity.START);
      field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
    } else {
      field.setSingleLine(true);
    }
    field.setFilters(new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(maxLength)});
    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
    params.bottomMargin = dp(8);
    field.setLayoutParams(params);
    return field;
  }

  private TextView label(String value) {
    TextView view = text(value, 13, true);
    view.setTextColor(color(com.deepseekharness.app.R.color.shell_text_secondary));
    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
    params.topMargin = dp(12);
    params.bottomMargin = dp(7);
    view.setLayoutParams(params);
    return view;
  }

  private TextView hint(String value) {
    TextView view = text(value, 13, false);
    view.setTextColor(color(com.deepseekharness.app.R.color.shell_text_secondary));
    view.setLineSpacing(dp(3), 1f);
    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
    params.topMargin = dp(8);
    params.bottomMargin = dp(10);
    view.setLayoutParams(params);
    return view;
  }

  private TextView primary(String value, View.OnClickListener listener) {
    TextView view = action(value, listener);
    view.setGravity(Gravity.CENTER);
    view.setTextColor(0xFFFFFFFF);
    view.setBackgroundResource(com.deepseekharness.app.R.drawable.bg_yunshuxiu_button);
    return view;
  }

  private TextView secondary(String value, View.OnClickListener listener) {
    TextView view = action(value, listener);
    view.setGravity(Gravity.CENTER);
    view.setTextColor(color(com.deepseekharness.app.R.color.shell_text_secondary));
    return view;
  }

  private TextView action(String value, View.OnClickListener listener) {
    TextView view = text(value, 15, true);
    view.setGravity(Gravity.CENTER);
    view.setClickable(true);
    view.setFocusable(true);
    view.setOnClickListener(listener);
    view.setPadding(dp(12), dp(12), dp(12), dp(12));
    return view;
  }

  private TextView text(String value, float size, boolean bold) {
    TextView view = new TextView(this);
    view.setText(UiText.text(value));
    view.setTextSize(size);
    if (bold) view.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
    return view;
  }

  private LinearLayout vertical() {
    LinearLayout view = new LinearLayout(this);
    view.setOrientation(LinearLayout.VERTICAL);
    return view;
  }

  private int color(int id) {
    return getColor(id);
  }

  private int dp(int value) {
    return Math.round(value * getResources().getDisplayMetrics().density);
  }
}
