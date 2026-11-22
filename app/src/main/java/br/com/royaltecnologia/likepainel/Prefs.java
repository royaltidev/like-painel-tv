package br.com.royaltecnologia.likepainel;

import android.content.Context;
import android.content.SharedPreferences;

/** Base e token do painel, em SharedPreferences privado. */
final class Prefs {
    private static final String ARQUIVO = "like_painel";
    private static final String BASE = "base";
    private static final String TOKEN = "token";

    private Prefs() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE);
    }

    static String base(Context c) {
        return sp(c).getString(BASE, null);
    }

    static String token(Context c) {
        return sp(c).getString(TOKEN, null);
    }

    static boolean temToken(Context c) {
        String t = token(c);
        return t != null && !t.isEmpty() && base(c) != null;
    }

    static void salvar(Context c, String base, String token) {
        sp(c).edit().putString(BASE, base).putString(TOKEN, token).apply();
    }

    static void apagarToken(Context c) {
        sp(c).edit().remove(TOKEN).apply();
    }
}
