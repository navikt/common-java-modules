package no.nav.common.utils;

import static no.nav.common.utils.StringUtils.isEqualIgnoreCase;
import static no.nav.common.utils.StringUtils.notNullOrEmpty;
import static no.nav.common.utils.StringUtils.nullOrEmpty;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

@ResourceLock(Resources.LOCALE)
public class StringUtilsTest {

    @Test
    public void isEqualIgnoreCase_skal_handtere_null() {
        assertThat(isEqualIgnoreCase(null, null)).isTrue();
        assertThat(isEqualIgnoreCase(null, "test")).isFalse();
        assertThat(isEqualIgnoreCase("test", null)).isFalse();
        assertThat(isEqualIgnoreCase(null, "")).isFalse();
        assertThat(isEqualIgnoreCase("", null)).isFalse();
    }

    @Test
    public void isEqualIgnoreCase_skal_sammenligne_ascii_uten_a_ignorere_mellomrom() {
        assertThat(isEqualIgnoreCase("TEST", "test")).isTrue();
        assertThat(isEqualIgnoreCase("test", "annet")).isFalse();
        assertThat(isEqualIgnoreCase("", "")).isTrue();
        assertThat(isEqualIgnoreCase(" test", "test")).isFalse();
        assertThat(isEqualIgnoreCase("", " ")).isFalse();
    }

    @Test
    public void isEqualIgnoreCase_skal_bevare_unicode_sammenligning_med_root_locale() {
        medStandardLocale(Locale.ROOT, () -> {
            assertThat(isEqualIgnoreCase("Σ", "σ")).isTrue();
            assertThat(isEqualIgnoreCase("Σ", "ς")).isFalse();
            assertThat(isEqualIgnoreCase("İ", "i")).isFalse();
            assertThat(isEqualIgnoreCase("ß", "SS")).isFalse();
            assertThat(isEqualIgnoreCase("Æ", "æ")).isTrue();
        });
    }

    @Test
    public void isEqualIgnoreCase_skal_bruke_standard_locale_for_tyrkisk_i() {
        medStandardLocale(Locale.ROOT, () -> {
            assertThat(isEqualIgnoreCase("I", "i")).isTrue();
            assertThat(isEqualIgnoreCase("I", "ı")).isFalse();
        });
        medStandardLocale(Locale.forLanguageTag("tr-TR"), () -> {
            assertThat(isEqualIgnoreCase("I", "i")).isFalse();
            assertThat(isEqualIgnoreCase("I", "ı")).isTrue();
            assertThat(isEqualIgnoreCase("İ", "i")).isTrue();
        });
    }

    @Test
    public void notNullOrEmpty_() {
        assertThat(notNullOrEmpty(null)).isFalse();
        assertThat(notNullOrEmpty("")).isFalse();
        assertThat(notNullOrEmpty(" ")).isFalse();

        assertThat(notNullOrEmpty("a")).isTrue();
    }

    @Test
    public void nullOrEmpty_() {
        assertThat(nullOrEmpty(null)).isTrue();
        assertThat(nullOrEmpty("")).isTrue();
        assertThat(nullOrEmpty(" ")).isTrue();

        assertThat(nullOrEmpty("a")).isFalse();
    }

    @Test
    public void toString_() {
        assertThat(StringUtils.toString(null)).isEqualTo("");
        assertThat(StringUtils.toString("a")).isEqualTo("a");
    }

    @Test
    public void substring_from() {
        assertThat(StringUtils.substring(null, 5)).isEqualTo("");
        assertThat(StringUtils.substring("", 5)).isEqualTo("");
        assertThat(StringUtils.substring("abc", 5)).isEqualTo("");
        assertThat(StringUtils.substring("abc", 1)).isEqualTo("bc");
        assertThat(StringUtils.substring("abc", 0)).isEqualTo("abc");
        assertThat(StringUtils.substring("abc", -10)).isEqualTo("abc");
    }

    @Test
    public void substring_from_to() {
        assertThat(StringUtils.substring(null, 5, 10)).isEqualTo("");
        assertThat(StringUtils.substring("", 5, 1)).isEqualTo("");
        assertThat(StringUtils.substring("abc", 5, 10)).isEqualTo("");
        assertThat(StringUtils.substring("abc", 1, 3)).isEqualTo("bc");
        assertThat(StringUtils.substring("abc", 1, 10)).isEqualTo("bc");
        assertThat(StringUtils.substring("abc", 0)).isEqualTo("abc");
        assertThat(StringUtils.substring("abc", -10, 50)).isEqualTo("abc");
        assertThat(StringUtils.substring("abc", -10, -50)).isEqualTo("");
    }

    private static void medStandardLocale(Locale locale, Runnable assertions) {
        Locale originalLocale = Locale.getDefault();
        Locale originalDisplayLocale = Locale.getDefault(Locale.Category.DISPLAY);
        Locale originalFormatLocale = Locale.getDefault(Locale.Category.FORMAT);
        try {
            Locale.setDefault(locale);
            assertions.run();
        } finally {
            Locale.setDefault(originalLocale);
            Locale.setDefault(Locale.Category.DISPLAY, originalDisplayLocale);
            Locale.setDefault(Locale.Category.FORMAT, originalFormatLocale);
        }
    }
}
