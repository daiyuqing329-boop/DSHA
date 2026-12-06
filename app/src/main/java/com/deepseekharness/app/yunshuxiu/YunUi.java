package com.deepseekharness.app.yunshuxiu;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.deepseekharness.app.R;

final class YunUi {
  private YunUi() {}

  static int dp(Context context, float value) {
    return Math.round(value * context.getResources().getDisplayMetrics().density);
  }

  static final int PAGE_BACKGROUND = 0xFFF4F6F1;
  static final int CARD_BACKGROUND = 0xFFFFFDF8;
  static final int PRIMARY_TEXT = 0xFF14343A;
  static final int SECONDARY_TEXT = 0xFF5C706C;
  static final int MUTED_TEXT = 0xFF7C8D88;
  static final int LINE = 0x14244B43;

  static int color(Context context, int id) {
    if (id == R.color.shell_text) return PRIMARY_TEXT;
    if (id == R.color.shell_text_secondary) return SECONDARY_TEXT;
    if (id == R.color.shell_text_muted) return MUTED_TEXT;
    if (id == R.color.shell_line) return LINE;
    return context.getColor(id);
  }

  static TextView text(Context context, String value, float size, int color, boolean bold) {
    TextView view = new TextView(context);
    view.setText(value);
    view.setTextSize(size);
    view.setTextColor(color);
    view.setIncludeFontPadding(false);
    if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
    return view;
  }

  static LinearLayout column(Context context) {
    LinearLayout layout = new LinearLayout(context);
    layout.setOrientation(LinearLayout.VERTICAL);
    return layout;
  }

  static LinearLayout row(Context context) {
    LinearLayout layout = new LinearLayout(context);
    layout.setOrientation(LinearLayout.HORIZONTAL);
    layout.setGravity(Gravity.CENTER_VERTICAL);
    return layout;
  }

  static GradientDrawable round(int color, float radiusDp, Context context) {
    GradientDrawable drawable = new GradientDrawable();
    drawable.setColor(color);
    drawable.setCornerRadius(dp(context, radiusDp));
    return drawable;
  }

  static GradientDrawable card(Context context) {
    GradientDrawable drawable = round(CARD_BACKGROUND, 22, context);
    drawable.setStroke(dp(context, 1), LINE);
    return drawable;
  }

  static TextView pill(Context context, String value, int accent) {
    TextView view = text(context, value, 11.5f, blend(accent, 0xFF14343A, 0.45f), true);
    view.setGravity(Gravity.CENTER);
    view.setPadding(dp(context, 10), dp(context, 5), dp(context, 10), dp(context, 5));
    view.setBackground(round(withAlpha(accent, 0.14f), 100, context));
    return view;
  }

  static TextView avatar(Context context, CompanionCharacter character, int sizeDp, float textSize) {
    TextView avatar = text(context, initial(character.name), textSize, Color.WHITE, true);
    avatar.setGravity(Gravity.CENTER);
    avatar.setBackground(round(character.accentColor, sizeDp / 2f, context));
    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(context, sizeDp), dp(context, sizeDp));
    avatar.setLayoutParams(params);
    return avatar;
  }

  static String initial(String name) {
    if (name == null || name.trim().isEmpty()) return "舒";
    return name.trim().substring(0, 1);
  }

  static int withAlpha(int color, float alpha) {
    return Color.argb(Math.round(255 * alpha), Color.red(color), Color.green(color), Color.blue(color));
  }

  static int blend(int from, int to, float ratio) {
    float inverse = 1f - ratio;
    return Color.rgb(
        Math.round(Color.red(from) * inverse + Color.red(to) * ratio),
        Math.round(Color.green(from) * inverse + Color.green(to) * ratio),
        Math.round(Color.blue(from) * inverse + Color.blue(to) * ratio));
  }

  static View spacer(Context context, int heightDp) {
    View view = new View(context);
    view.setLayoutParams(new LinearLayout.LayoutParams(1, dp(context, heightDp)));
    return view;
  }

  static LinearLayout pagePadding(Context context, LinearLayout content) {
    content.setPadding(dp(context, 18), dp(context, 12), dp(context, 18), dp(context, 108));
    return content;
  }
}
