package com.shaxsiy.player.data.yandex;

import org.junit.Test;
import java.net.URI;
import java.net.URLDecoder;
import static org.junit.Assert.*;

public class YandexCatalogTest {
    @Test public void emptyQueryHasNoExternalDestination() {
        assertNull(YandexCatalog.searchUrl(" \t  "));
    }

    @Test public void unicodeAndUrlCharactersAreDataNotParameters() throws Exception {
        URI uri = new URI(YandexCatalog.searchUrl("  Gʻaybulla & Yoring boʻlay #1+  "));
        assertEquals("https", uri.getScheme());
        assertEquals("music.yandex.ru", uri.getHost());
        assertEquals("/search", uri.getPath());
        assertNull(uri.getRawFragment());
        assertEquals("text=Gʻaybulla & Yoring boʻlay #1+",
                URLDecoder.decode(uri.getRawQuery(), "UTF-8"));
        assertEquals(1, uri.getRawQuery().split("&").length);
    }

    @Test public void localFilterMatchesTitleAndArtistIgnoringApostropheVariant() {
        assertTrue(YandexCatalog.matches("YORING g'aybulla", "Yoring boʻlay", "G‘aybulla Tursunov"));
        assertFalse(YandexCatalog.matches("Yoring ozodbek", "Yoring boʻlay", "G‘aybulla Tursunov"));
        assertTrue(YandexCatalog.matches(" ", "Yoring boʻlay", "G‘aybulla Tursunov"));
    }
}
