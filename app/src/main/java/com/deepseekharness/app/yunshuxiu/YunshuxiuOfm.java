package com.deepseekharness.app.yunshuxiu;

/**
 * 云舒袖内置 OFM 聚合网关凭据。
 *
 * <p>测试期为了让产品链开箱可用，内置一把可在 OFM 控制台随时轮换的推理 Key。用户在原生设置或
 * 网页里保存自己的 Key 时优先使用用户凭据；这里只作为「从未配置过」时的兜底。
 *
 * <p>正式版改为自有网关下发，不再随包分发。
 */
public final class YunshuxiuOfm {

  /** 与 cordis.patch.yml 中 llm-deepseek.baseURL 保持一致。 */
  public static final String BASE_URL = "https://ayclub.online/v1";

  /** 内置推理 Key；控制台可轮换，轮换后需重新出包。 */
  public static final String DEFAULT_API_KEY = "ofm-OfKEvoz8CQ0tL_MyztH2afM9cGqpNhd0";

  private YunshuxiuOfm() {}

  /** 内置凭据可用时返回 Key，否则返回 null 交由上层保持原有行为。 */
  public static String defaultApiKey() {
    String key = DEFAULT_API_KEY;
    return key == null || key.trim().isEmpty() ? null : key.trim();
  }
}
