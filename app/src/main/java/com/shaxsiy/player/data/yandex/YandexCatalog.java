package com.shaxsiy.player.data.yandex;

import java.net.URLEncoder;
import java.util.Locale;

/** Public catalogue navigation and matching for already loaded favourites. */
public final class YandexCatalog {
    private static final String PUBLIC_SEARCH = "https://music.yandex.ru/search?text=";

    private YandexCatalog() {}

    /** The query is the only data sent to the public search page. */
    public static String searchUrl(String query) {
        String text = query.trim();
        if (text.isEmpty()) return null;
        try {
            return PUBLIC_SEARCH + URLEncoder.encode(text, "UTF-8").replace("+", "%20");
        } catch (java.io.UnsupportedEncodingException impossible) {
            throw new AssertionError(impossible);
        }
    }

    public static boolean matches(String query, String title, String artist) {
        String haystack = normalize(title) + " " + normalize(artist);
        for (String word : normalize(query).split("\\s+")) {
            if (!haystack.contains(word)) return false;
        }
        return true;
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT)
                .replace('\u02BB', '\'').replace('\u02BC', '\'')
                .replace('\u2018', '\'').replace('\u2019', '\'')
                .replace('`', '\'').trim();
    }
}
