package com.deepseekharness.app.yunshuxiu;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** 内置角色市场；以后替换为账号服务端下发的同 schema 数据即可。 */
public final class MarketTemplates {
  private MarketTemplates() {}

  public static List<CompanionCharacter> load(Context context) {
    List<CompanionCharacter> result = new ArrayList<>();
    try (InputStream in = context.getAssets().open("yunshuxiu-market.json");
        ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      byte[] buffer = new byte[4096];
      int count;
      while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
      JSONObject root = new JSONObject(out.toString(StandardCharsets.UTF_8.name()));
      JSONArray characters = root.getJSONArray("characters");
      for (int i = 0; i < characters.length(); i++)
        result.add(CompanionCharacter.fromJson(characters.getJSONObject(i)));
    } catch (Exception ignored) {
      result.add(CompanionCharacter.createDefault());
    }
    return result;
  }
}
