# Parsing, Classification & Extensibility

## `LinkMetadata` Model

Every successful `fetch()` or `parse()` returns an immutable `LinkMetadata` object:

| Field | Type | Description |
| :--- | :--- | :--- |
| `url` | `String` | Normalized URL that was requested. |
| `finalUrl` | `String` | Canonical URL (`og:url` or `<link rel="canonical">`), falling back to the final post-redirect URL. |
| `title` | `String?` | Extracted page title. |
| `description` | `String?` | Extracted summary/description. |
| `imageUrl` | `String?` | Resolved absolute URL of the primary preview image. |
| `faviconUrl` | `String?` | Resolved absolute URL of the site icon (`apple-touch-icon` / `icon`). |
| `siteName` | `String?` | Site or application name (`og:site_name` / `application-name`). |
| `contentType` | `LinkContentType` | High-level link category (`WEBPAGE`, `PROFILE`, `VIDEO`, `IMAGE`, `AUDIO`, `ARTICLE`). |
| `mediaType` | `String?` | Raw `og:type` value (for example, `"article"`, `"video.other"`, `"website"`). |
| `author` | `String?` | Author metadata (`meta[name=author]` / `article:author`). |
| `themeColor` | `String?` | Page accent color (`meta[name=theme-color]`, e.g., `"#0F172A"`). |
| `hasPreviewContent` | `Boolean` | Computed property — `true` when `title` or `description` is non-blank. |

---

## Extraction Priority

`HtmlMetadataParser` extracts each field using a strict fallback hierarchy and sanitizes empty or literal `"null"` strings:

| Field | Priority Order |
| :--- | :--- |
| **Title** | `og:title` → `twitter:title` → `<title>` |
| **Description** | `og:description` → `twitter:description` → `meta[name=description]` |
| **Image URL** | `og:image:secure_url` → `og:image` → `twitter:image` → `twitter:image:src` → `meta[itemprop=image]` → `meta[name=image]` → `link[rel=image_src]` → first content `<img>` with `width >= 200` and `height >= 200` → *(optional)* icon fallback |
| **Favicon URL** | `link[rel~=apple-touch-icon]` → `link[rel~=shortcut icon]` → `link[rel=icon]` → `link[rel~=icon]` |
| **Canonical URL** | `og:url` → `link[rel=canonical]` → post-redirect `finalUrl` |
| **Site Name** | `og:site_name` → `meta[name=application-name]` |
| **Author** | `meta[name=author]` → `article:author` |

All relative (`cover.png`), root-relative (`/assets/cover.png`), and protocol-relative (`//cdn.example.com/cover.png`) URLs are automatically resolved to absolute URLs via `UrlResolver`.

---

## Link Classification (`LinkContentType`)

`DefaultContentTypeClassifier` classifies every link into one of six enum values:

- `LinkContentType.VIDEO` — YouTube (`watch`, `shorts`, `youtu.be`), Vimeo, TikTok videos, Instagram Reels, Facebook Watch, X/Twitter videos, Twitch clips/VODs, direct video files (`.mp4`, `.webm`, `.mov`, `.m3u8`, etc.), or `og:type` starting with `video`
- `LinkContentType.PROFILE` — Social & creator profiles (GitHub user pages, X/Twitter, Instagram, LinkedIn `/in/`, Medium `/@`, Threads `/@`, YouTube `/@`, Reddit `/u/`, Twitch channels, `wa.me/`, generic `/profile/`, `/user/`, `/@handle`)
- `LinkContentType.IMAGE` — Direct image URLs (`.png`, `.jpg`, `.jpeg`, `.webp`, `.gif`, `.svg`, `.avif`)
- `LinkContentType.AUDIO` — Direct audio URLs (`.mp3`, `.wav`, `.ogg`, `.flac`, `.m4a`, `.aac`) or `og:type` starting with `music`/`audio`
- `LinkContentType.ARTICLE` — Pages with `og:type` starting with `article`
- `LinkContentType.WEBPAGE` — Default fallback for all other links

---

## Offline HTML Parsing

If you already fetched HTML yourself (or want to parse cached markup without network access), call `snag.parse()`:

```kotlin
val snag = Snag()
val metadata = snag.parse(
    html = rawHtml,
    url = "https://example.com/blog/post",
)
```

---

## Extending Snag

All three pipeline stages are pluggable `fun interface`s:

### Custom `ContentTypeClassifier`

```kotlin
val snag = Snag {
    val defaultClassifier = DefaultContentTypeClassifier()
    classifier = ContentTypeClassifier { url, ogType ->
        if (url.contains("podcasts.example.com")) {
            LinkContentType.AUDIO
        } else {
            defaultClassifier.classify(url, ogType)
        }
    }
}
```

### Custom `MetadataParser`

```kotlin
val snag = Snag {
    val defaultParser = HtmlMetadataParser()
    parser = MetadataParser { html, url, finalUrl ->
        val base = defaultParser.parse(html, url, finalUrl)
        base.copy(title = base.title?.removeSuffix(" | MySite"))
    }
}
```

### Custom `LinkFetcher`

```kotlin
val snag = Snag {
    fetcher = LinkFetcher { url, userAgent ->
        FetchResponse(
            finalUrl = url,
            html = myCustomCacheOrClient.getHtml(url, userAgent),
        )
    }
}
```
