package org.law_app.backend.seo;

import java.util.List;
import java.util.Map;

/**
 * Tiện ích dựng HTML văn bản thuần cho TRÌNH QUÉT (Googlebot, Semrush, bot mạng xã hội, bot AI).
 *
 * <p>Website là SPA React nên HTML thô chỉ có {@code <div id="root">} rỗng: 0 liên kết, 0 thẻ h1,
 * 166 ký tự văn bản. Trình quét không chạy JavaScript không thấy gì để đọc cũng không có liên kết
 * để đi tiếp — đó là lý do Semrush chỉ quét được 2 trang trên toàn site.
 *
 * <p>QUY TẮC BẮT BUỘC: HTML sinh ra ở đây phải lấy từ CÙNG nguồn dữ liệu mà SPA dùng, không thêm từ
 * khoá, không đổi nội dung. Trả nội dung khác nhau cho bot và cho người là cloaking và bị Google
 * phạt. Dynamic rendering chỉ hợp lệ khi hai bên tương đương.
 */
public final class CrawlerHtml {

  private CrawlerHtml() {}

  public static final String SITE = "https://luatpoip.com";

  /** Escape ký tự đặc biệt để không vỡ thuộc tính hoặc chèn được thẻ lạ. */
  public static String esc(String s) {
    if (s == null) return "";
    return s.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;");
  }

  /**
   * Rút HTML của trình soạn thảo thành văn bản thuần, giữ lại ranh giới đoạn.
   *
   * <p>Cố ý KHÔNG giữ lại thẻ HTML gốc. Lọc HTML bằng biểu thức chính quy là cách làm sai kinh điển
   * và luôn có đường lách; nội dung này do admin nhập nhưng trang lại phục vụ bất kỳ ai giả
   * User-Agent bot, nên bỏ hết thẻ là biên an toàn duy nhất chắc chắn đúng. Trình quét cần chữ,
   * không cần định dạng.
   */
  public static List<String> htmlToParagraphs(String html) {
    if (html == null || html.isBlank()) return List.of();
    String s = html;
    // Bỏ hẳn phần không phải nội dung đọc được
    s = s.replaceAll("(?is)<script.*?</script>", " ");
    s = s.replaceAll("(?is)<style.*?</style>", " ");
    // Thẻ kết thúc khối -> dấu ngắt đoạn
    s = s.replaceAll("(?i)</(p|div|h[1-6]|li|tr|blockquote|section|article)\\s*>", "\n\n");
    s = s.replaceAll("(?i)<br\\s*/?>", "\n");
    // Bỏ toàn bộ thẻ còn lại
    s = s.replaceAll("(?s)<[^>]*>", " ");
    s = decodeEntities(s);
    String[] parts = s.split("\n{2,}");
    return java.util.Arrays.stream(parts)
        .map(p -> p.replaceAll("\\s+", " ").trim())
        .filter(p -> !p.isEmpty())
        .toList();
  }

  private static final Map<String, String> ENTITIES =
      Map.of(
          "&nbsp;", " ",
          "&amp;", "&",
          "&lt;", "<",
          "&gt;", ">",
          "&quot;", "\"",
          "&#39;", "'",
          "&apos;", "'",
          "&hellip;", "…",
          "&mdash;", "—",
          "&ndash;", "–");

  private static String decodeEntities(String s) {
    String out = s;
    for (Map.Entry<String, String> e : ENTITIES.entrySet()) {
      out = out.replace(e.getKey(), e.getValue());
    }
    // Thực thể dạng số, ví dụ &#8220;
    return out.replaceAll("&#(\\d{1,6});", "").replaceAll("&[a-zA-Z]{2,10};", "");
  }

  /** Escape ký tự đặc biệt cho chuỗi JSON (và tránh </script> phá vỡ thẻ JSON-LD). */
  public static String jsonEsc(String s) {
    if (s == null) return "";
    StringBuilder sb = new StringBuilder(s.length() + 16);
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      switch (c) {
        case '\\' -> sb.append("\\\\");
        case '"' -> sb.append("\\\"");
        case '\n' -> sb.append("\\n");
        case '\r' -> sb.append("\\r");
        case '\t' -> sb.append("\\t");
        case '\b' -> sb.append("\\b");
        case '\f' -> sb.append("\\f");
        default -> {
          if (c < 0x20) {
            sb.append(String.format("\\u%04x", (int) c));
          } else {
            sb.append(c);
          }
        }
      }
    }
    return sb.toString().replace("</", "<\\/");
  }

  /** Rút gọn văn bản thuần theo ranh giới từ để giữ meta description / title gọn trên SERP. */
  public static String clampText(String text, int maxLen) {
    if (text == null) return "";
    String normalized = text.replaceAll("\\s+", " ").trim();
    if (maxLen <= 0 || normalized.length() <= maxLen) return normalized;
    if (maxLen <= 1) return normalized.substring(0, maxLen);
    int limit = maxLen - 1;
    int cut = normalized.lastIndexOf(' ', limit);
    if (cut < maxLen / 2) {
      cut = limit;
    }
    return normalized.substring(0, cut).trim() + "…";
  }

  /** JSON-LD LegalService chuẩn của Luật POIP Legal (đồng bộ với index.html & Footer). */
  public static String legalServiceJsonLd() {
    return "{\n"
        + "  \"@context\": \"https://schema.org\",\n"
        + "  \"@type\": \"LegalService\",\n"
        + "  \"@id\": \"" + SITE + "/#organization\",\n"
        + "  \"url\": \"" + SITE + "\",\n"
        + "  \"name\": \"Luật POIP Legal\",\n"
        + "  \"legalName\": \"CÔNG TY TNHH POIP LEGAL\",\n"
        + "  \"alternateName\": \"POIP LEGAL\",\n"
        + "  \"logo\": \"" + SITE + "/assets/images/og-logo.png\",\n"
        + "  \"image\": \"" + SITE + "/assets/images/og-logo.png\",\n"
        + "  \"telephone\": \"+84947600064\",\n"
        + "  \"email\": \"luatpoip@gmail.com\",\n"
        + "  \"taxID\": \"0111585280\",\n"
        + "  \"address\": {\n"
        + "    \"@type\": \"PostalAddress\",\n"
        + "    \"streetAddress\": \"Số 70 Ngách 6, Ngõ 10 Tả Thanh Oai\",\n"
        + "    \"addressLocality\": \"xã Đại Thanh\",\n"
        + "    \"addressRegion\": \"Hà Nội\",\n"
        + "    \"addressCountry\": \"VN\"\n"
        + "  },\n"
        + "  \"areaServed\": \"VN\",\n"
        + "  \"sameAs\": [\n"
        + "    \"https://www.facebook.com/profile.php?id=61577813197981\",\n"
        + "    \"https://www.youtube.com/@PoipLaw\"\n"
        + "  ]\n"
        + "}";
  }

  public static String serviceJsonLd(String name, String description, String url, String image) {
    String img = (image != null && !image.isBlank()) ? image : SITE + "/assets/images/og-logo.png";
    return "{\n"
        + "  \"@context\": \"https://schema.org\",\n"
        + "  \"@type\": \"Service\",\n"
        + "  \"name\": \"" + jsonEsc(name) + "\",\n"
        + "  \"description\": \"" + jsonEsc(clampText(description, 300)) + "\",\n"
        + "  \"url\": \"" + jsonEsc(url) + "\",\n"
        + "  \"image\": \"" + jsonEsc(img) + "\",\n"
        + "  \"provider\": {\"@id\": \"" + SITE + "/#organization\"},\n"
        + "  \"areaServed\": \"VN\"\n"
        + "}";
  }

  public static String articleJsonLd(
      String headline,
      String description,
      String url,
      String image,
      String authorName,
      String datePublished) {
    String img = (image != null && !image.isBlank()) ? image : SITE + "/assets/images/og-logo.png";
    String authorJson =
        (authorName != null && !authorName.isBlank())
            ? "{\"@type\": \"Person\", \"name\": \"" + jsonEsc(authorName) + "\"}"
            : "{\"@id\": \"" + SITE + "/#organization\"}";
    StringBuilder sb = new StringBuilder();
    sb.append("{\n")
        .append("  \"@context\": \"https://schema.org\",\n")
        .append("  \"@type\": \"NewsArticle\",\n")
        .append("  \"headline\": \"").append(jsonEsc(headline)).append("\",\n")
        .append("  \"description\": \"").append(jsonEsc(clampText(description, 300))).append("\",\n")
        .append("  \"url\": \"").append(jsonEsc(url)).append("\",\n")
        .append("  \"mainEntityOfPage\": \"").append(jsonEsc(url)).append("\",\n")
        .append("  \"image\": \"").append(jsonEsc(img)).append("\",\n");
    if (datePublished != null && !datePublished.isBlank()) {
      sb.append("  \"datePublished\": \"").append(jsonEsc(datePublished)).append("\",\n");
    }
    sb.append("  \"author\": ").append(authorJson).append(",\n")
        .append("  \"publisher\": {\"@id\": \"").append(SITE).append("/#organization\"}\n")
        .append("}");
    return sb.toString();
  }

  public static String breadcrumbJsonLd(List<String[]> items) {
    StringBuilder sb = new StringBuilder();
    sb.append("{\n")
        .append("  \"@context\": \"https://schema.org\",\n")
        .append("  \"@type\": \"BreadcrumbList\",\n")
        .append("  \"itemListElement\": [\n");
    for (int i = 0; i < items.size(); i++) {
      String[] item = items.get(i);
      sb.append("    {\"@type\": \"ListItem\", \"position\": ")
          .append(i + 1)
          .append(", \"name\": \"")
          .append(jsonEsc(item[1]))
          .append("\", \"item\": \"")
          .append(jsonEsc(item[0]))
          .append("\"}");
      if (i < items.size() - 1) sb.append(",");
      sb.append("\n");
    }
    sb.append("  ]\n}");
    return sb.toString();
  }

  public static String jobPostingJsonLd(
      String title,
      String description,
      String url,
      String datePosted,
      String location,
      String employmentType) {
    String loc = (location != null && !location.isBlank()) ? location : "Hà Nội";
    StringBuilder sb = new StringBuilder();
    sb.append("{\n")
        .append("  \"@context\": \"https://schema.org\",\n")
        .append("  \"@type\": \"JobPosting\",\n")
        .append("  \"title\": \"").append(jsonEsc(title)).append("\",\n")
        .append("  \"description\": \"").append(jsonEsc(clampText(description, 500))).append("\",\n")
        .append("  \"url\": \"").append(jsonEsc(url)).append("\",\n");
    if (datePosted != null && !datePosted.isBlank()) {
      sb.append("  \"datePosted\": \"").append(jsonEsc(datePosted)).append("\",\n");
    }
    if (employmentType != null && !employmentType.isBlank()) {
      sb.append("  \"employmentType\": \"").append(jsonEsc(employmentType)).append("\",\n");
    }
    sb.append("  \"hiringOrganization\": {\"@id\": \"").append(SITE).append("/#organization\"},\n")
        .append("  \"jobLocation\": {\n")
        .append("    \"@type\": \"Place\",\n")
        .append("    \"address\": {\n")
        .append("      \"@type\": \"PostalAddress\",\n")
        .append("      \"addressLocality\": \"").append(jsonEsc(loc)).append("\",\n")
        .append("      \"addressCountry\": \"VN\"\n")
        .append("    }\n")
        .append("  }\n")
        .append("}");
    return sb.toString();
  }

  /** Đầu tài liệu: thẻ meta, canonical, Open Graph, Twitter. */
  public static String head(String title, String desc, String image, String url, String ogType) {
    return head(title, desc, image, url, ogType, new String[0]);
  }

  /** Đầu tài liệu kèm JSON-LD (LegalService mặc định + các block bổ sung theo từng loại trang). */
  public static String head(
      String title, String desc, String image, String url, String ogType, String... extraJsonLd) {
    String t = esc(title);
    String d = esc(clampText(desc, 160));
    StringBuilder sb = new StringBuilder();
    sb.append("<!doctype html>\n<html lang=\"vi\"><head>\n")
        .append("<meta charset=\"utf-8\">\n")
        .append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n")
        .append("<title>").append(t).append("</title>\n")
        .append("<meta name=\"description\" content=\"").append(d).append("\">\n")
        .append("<link rel=\"canonical\" href=\"").append(esc(url)).append("\">\n")
        .append("<meta property=\"og:type\" content=\"").append(esc(ogType)).append("\">\n")
        .append("<meta property=\"og:site_name\" content=\"Luật POIP Legal\">\n")
        .append("<meta property=\"og:locale\" content=\"vi_VN\">\n")
        .append("<meta property=\"og:title\" content=\"").append(t).append("\">\n")
        .append("<meta property=\"og:description\" content=\"").append(d).append("\">\n")
        .append("<meta property=\"og:image\" content=\"").append(esc(image)).append("\">\n")
        .append("<meta property=\"og:url\" content=\"").append(esc(url)).append("\">\n")
        .append("<meta name=\"twitter:card\" content=\"summary_large_image\">\n")
        .append("<meta name=\"twitter:title\" content=\"").append(t).append("\">\n")
        .append("<meta name=\"twitter:description\" content=\"").append(d).append("\">\n")
        .append("<meta name=\"twitter:image\" content=\"").append(esc(image)).append("\">\n")
        .append("<script type=\"application/ld+json\">\n")
        .append(legalServiceJsonLd())
        .append("\n</script>\n");
    if (extraJsonLd != null) {
      for (String jsonLd : extraJsonLd) {
        if (jsonLd != null && !jsonLd.isBlank()) {
          sb.append("<script type=\"application/ld+json\">\n")
              .append(jsonLd)
              .append("\n</script>\n");
        }
      }
    }
    sb.append("</head><body>\n");
    return sb.toString();
  }

  /**
   * Trang "không tìm thấy" cho bot. Controller PHẢI đặt mã trạng thái 404 khi dùng trang này.
   *
   * <p>Trước đây URL không tồn tại vẫn trả 200 kèm trang điều hướng "để bot không vào ngõ cụt". Hậu
   * quả: Google coi mọi đường dẫn gõ bừa là trang thật, báo "Soft 404" và trang trùng lặp trong
   * Search Console, sửa đi sửa lại vẫn báo. Trả 404 thật + noindex, vẫn giữ khối điều hướng để bot
   * còn đường đi tiếp. Không đặt canonical: URL này không có bản gốc nào.
   */
  public static String notFound(List<String[]> serviceLinks) {
    return "<!doctype html>\n<html lang=\"vi\"><head>\n"
        + "<meta charset=\"utf-8\">\n"
        + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n"
        + "<title>Không tìm thấy trang — Luật POIP Legal</title>\n"
        + "<meta name=\"robots\" content=\"noindex\">\n"
        + "</head><body>\n"
        + "<h1>Không tìm thấy trang</h1>\n"
        + "<p>Trang bạn tìm không tồn tại hoặc đã được di chuyển.</p>\n"
        + nav(serviceLinks)
        + footer();
  }

  /**
   * Khối điều hướng đặt cuối mỗi trang cho bot.
   *
   * <p>Đây mới là thứ chữa gốc bệnh: HTML thô của SPA không có liên kết nào nên trình quét vào
   * trang chủ là hết đường đi. Có khối này thì từ bất kỳ trang nào bot cũng lần được sang trang
   * khác, thay vì dừng lại sau 1-2 trang như báo cáo Semrush cho thấy.
   */
  public static String nav(List<String[]> serviceLinks) {
    StringBuilder sb = new StringBuilder();
    sb.append("<nav><h2>Dịch vụ của Luật POIP Legal</h2>\n<ul>\n");
    for (String[] s : serviceLinks) {
      sb.append("<li><a href=\"")
          .append(esc(SITE + s[0]))
          .append("\">")
          .append(esc(s[1]))
          .append("</a></li>\n");
    }
    sb.append("</ul>\n<ul>\n")
        .append(link("/", "Trang chủ"))
        .append(link("/dich-vu", "Tất cả dịch vụ"))
        .append(link("/tin-tuc", "Tin tức"))
        .append(link("/ve-chung-toi", "Về chúng tôi"))
        .append(link("/lien-he", "Liên hệ"))
        .append(link("/tuyen-dung", "Tuyển dụng"))
        .append("</ul>\n</nav>\n");
    return sb.toString();
  }

  private static String link(String href, String label) {
    return "<li><a href=\"" + esc(SITE + href) + "\">" + esc(label) + "</a></li>\n";
  }

  public static String footer() {
    return "<footer><p>CÔNG TY TNHH POIP LEGAL — Hotline 0947 600 064 — luatpoip@gmail.com</p>"
        + "<p>Số 70 Ngách 6, Ngõ 10 Tả Thanh Oai, xã Đại Thanh, Hà Nội</p></footer>\n"
        + "</body></html>";
  }
}
