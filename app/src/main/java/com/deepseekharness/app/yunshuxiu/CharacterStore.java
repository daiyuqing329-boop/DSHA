package com.deepseekharness.app.yunshuxiu;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 角色仓库。角色 JSON 同时保存在 App 私有 SharedPreferences（UI 快速读取）和
 * DSH 的 /root/.dsh/yunshuxiu-characters.json（运行时只读）。后者通过原子替换更新。
 */
public final class CharacterStore {
  private static final String PREFS = "yunshuxiu-characters";
  private static final String KEY_CHARACTERS = "characters-v1";
  private static final String KEY_ACTIVE = "active-id";
  private static final String KEY_FULL_PROFILE = "full-profile";
  private static final String RUNTIME_FILE = "yunshuxiu-characters.json";

  private final Context context;
  private final SharedPreferences prefs;

  public CharacterStore(Context context) {
    this.context = context.getApplicationContext();
    this.prefs = this.context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
  }

  public List<CompanionCharacter> all() {
    List<CompanionCharacter> result = new ArrayList<>();
    try {
      JSONArray array = new JSONArray(prefs.getString(KEY_CHARACTERS, "[]"));
      for (int i = 0; i < array.length(); i++)
        result.add(CompanionCharacter.fromJson(array.getJSONObject(i)));
    } catch (Exception ignored) {
      // 损坏的偏好不应阻止聊天；下面回退到内置云舒袖并重新写回。
    }
    if (result.isEmpty()) {
      CompanionCharacter fallback = CompanionCharacter.createDefault();
      result.add(fallback);
      saveAll(result, fallback.id);
    }
    return result;
  }

  public CompanionCharacter active() {
    List<CompanionCharacter> characters = all();
    String activeId = prefs.getString(KEY_ACTIVE, "");
    for (CompanionCharacter character : characters)
      if (character.id.equals(activeId)) return character;
    return characters.get(0);
  }

  public void select(String id) {
    CompanionCharacter selected = null;
    for (CompanionCharacter character : all()) if (character.id.equals(id)) selected = character;
    if (selected == null) return;
    prefs.edit().putString(KEY_ACTIVE, id).apply();
    publishRuntime();
  }

  public CompanionCharacter save(CompanionCharacter character) {
    List<CompanionCharacter> characters = all();
    if (character.id == null || character.id.isEmpty())
      character.id = "custom-" + UUID.randomUUID();
    character.updatedAt = System.currentTimeMillis();
    boolean replaced = false;
    for (int i = 0; i < characters.size(); i++) {
      if (characters.get(i).id.equals(character.id)) {
        characters.set(i, character);
        replaced = true;
        break;
      }
    }
    if (!replaced) characters.add(character);
    saveAll(characters, character.id);
    return character;
  }

  public void delete(String id) {
    List<CompanionCharacter> characters = all();
    if (characters.size() <= 1) return;
    String active = active().id;
    for (int i = characters.size() - 1; i >= 0; i--)
      if (characters.get(i).id.equals(id)) characters.remove(i);
    if (active.equals(id)) active = characters.get(0).id;
    saveAll(characters, active);
  }

  public boolean fullProfile() {
    return prefs.getBoolean(KEY_FULL_PROFILE, true);
  }

  public void setFullProfile(boolean value) {
    prefs.edit().putBoolean(KEY_FULL_PROFILE, value).apply();
    publishRuntime();
  }

  /** 供 Web 插件读取；不暴露 API Key 或会话内容。 */
  public File runtimeFile() {
    return new File(dshHome(), RUNTIME_FILE);
  }

  private File dshHome() {
    File files = context.getFilesDir();
    File stable = new File(files, com.deepseekharness.app.backup.UserDataLayout.STABLE);
    File record = new File(files, com.deepseekharness.app.backup.UserDataLayout.RECORD);
    if (!record.isFile())
      record = new File(files, com.deepseekharness.app.backup.UserDataLayout.RECORD + ".previous");
    if (record.isFile()) {
      try {
        JSONObject json = new JSONObject(readText(record));
        if ("STABLE".equals(json.optString("home"))) return stable;
        if ("LEGACY".equals(json.optString("home")))
          return new File(files, com.deepseekharness.app.backup.UserDataLayout.LEGACY);
      } catch (Exception ignored) {
        // 记录损坏时使用与 UserDataLayout.selected() 相同的目录存在性回退。
      }
    }
    if (stable.isDirectory()) return stable;
    return new File(files, com.deepseekharness.app.backup.UserDataLayout.LEGACY);
  }

  private static String readText(File file) throws java.io.IOException {
    try (java.io.FileInputStream in = new java.io.FileInputStream(file)) {
      byte[] bytes = new byte[(int) Math.min(file.length(), 4096)];
      int read = in.read(bytes);
      return new String(bytes, 0, Math.max(0, read), java.nio.charset.StandardCharsets.UTF_8);
    }
  }

  private void saveAll(List<CompanionCharacter> characters, String activeId) {
    JSONArray array = new JSONArray();
    try {
      for (CompanionCharacter character : characters) array.put(character.toJson());
      prefs.edit()
          .putString(KEY_CHARACTERS, array.toString())
          .putString(KEY_ACTIVE, activeId)
          .apply();
      publishRuntime(characters, activeId);
    } catch (Exception ignored) {
    }
  }

  /** 原子写，避免运行时恰好读到半个 JSON；目录尚未部署时跳过，启动后会再次发布。 */
  public void publishRuntime() {
    publishRuntime(all(), active().id);
  }

  private void publishRuntime(List<CompanionCharacter> characters, String activeId) {
    try {
      File home = dshHome();
      if (!home.isDirectory()) return;
      JSONObject root = new JSONObject()
          .put("schema", 1)
          .put("activeId", activeId)
          .put("fullProfile", fullProfile());
      JSONArray array = new JSONArray();
      String activePrompt = "";
      for (CompanionCharacter character : characters) {
        array.put(character.toJson());
        if (character.id.equals(activeId)) activePrompt = character.prompt(fullProfile());
      }
      root.put("characters", array).put("activePrompt", activePrompt);
      File target = new File(home, RUNTIME_FILE);
      File temporary = new File(home, RUNTIME_FILE + ".tmp");
      try (java.io.FileOutputStream out = new java.io.FileOutputStream(temporary, false)) {
        out.write(root.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        out.getFD().sync();
      }
      if (!temporary.renameTo(target)) {
        try (java.io.FileOutputStream out = new java.io.FileOutputStream(target, false)) {
          out.write(root.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
        temporary.delete();
      }
      // proot 内的 dsh 与 App 属于同一应用 UID；仅所有者可读写。
      target.setReadable(false, false);
      target.setReadable(true, true);
    } catch (Exception ignored) {
    }
  }
}
