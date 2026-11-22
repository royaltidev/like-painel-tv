package br.com.royaltecnologia.likepainel;

import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLEncoder;
import java.util.Locale;

/** Lógica pura (sem Android), coberta por testes unitários. */
public final class LikeLogica {

    private LikeLogica() {
    }

    /**
     * Valida e normaliza o endereço do Like (sem barra final).
     * Retorna null se inválido. http só é aceito quando permitirHttp (build debug).
     */
    public static String normalizarBase(String entrada, boolean permitirHttp) {
        if (entrada == null) return null;
        String texto = entrada.trim();
        if (texto.isEmpty()) return null;
        URI uri;
        try {
            uri = new URI(texto);
        } catch (URISyntaxException e) {
            return null;
        }
        String esquema = uri.getScheme();
        if (esquema == null) return null;
        esquema = esquema.toLowerCase(Locale.ROOT);
        boolean https = esquema.equals("https");
        boolean http = esquema.equals("http");
        if (!https && !(http && permitirHttp)) return null;
        String host = uri.getHost();
        if (host == null || host.isEmpty()) return null;
        if (uri.getRawUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null) {
            return null;
        }
        StringBuilder base = new StringBuilder(esquema).append("://").append(host.toLowerCase(Locale.ROOT));
        if (uri.getPort() != -1) base.append(':').append(uri.getPort());
        String caminho = uri.getRawPath();
        if (caminho != null) base.append(caminho);
        int fim = base.length();
        while (fim > 0 && base.charAt(fim - 1) == '/') fim--;
        return base.substring(0, fim);
    }

    /** Endereço do painel; o token vai no fragmento para não chegar ao servidor nem aos logs. */
    public static String urlPainel(String base, String token) {
        try {
            return base + "/tv#token=" + URLEncoder.encode(token, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    public static boolean codigoValido(String codigo) {
        if (codigo == null || codigo.length() != 6) return false;
        for (int i = 0; i < 6; i++) {
            char c = codigo.charAt(i);
            if (c < '0' || c > '9') return false;
        }
        return true;
    }

    /** Mensagem para o status HTTP do pareamento (200 não gera mensagem). */
    public static String mensagemErroHttp(int status) {
        if (status == 400 || status == 404) return "Código inválido ou expirado. Gere outro no Like.";
        if (status == 429) return "Muitas tentativas. Aguarde alguns minutos.";
        return "Erro inesperado (HTTP " + status + ").";
    }

    /** Mesma origem (esquema, host e porta efetiva) que a base. */
    public static boolean mesmaOrigem(String base, String url) {
        if (base == null || url == null) return false;
        try {
            URI a = new URI(base);
            URI b = new URI(url);
            if (a.getScheme() == null || b.getScheme() == null) return false;
            if (a.getHost() == null || b.getHost() == null) return false;
            return a.getScheme().equalsIgnoreCase(b.getScheme())
                    && a.getHost().equalsIgnoreCase(b.getHost())
                    && portaEfetiva(a) == portaEfetiva(b);
        } catch (URISyntaxException e) {
            return false;
        }
    }

    /** A url é a própria base ou está abaixo dela (evita confundir exemplo.com com exemplo.com.evil). */
    public static boolean urlComecaComBase(String base, String url) {
        if (base == null || base.isEmpty() || url == null || !url.startsWith(base)) return false;
        if (url.length() == base.length()) return true;
        char c = url.charAt(base.length());
        return c == '/' || c == '?' || c == '#';
    }

    private static int portaEfetiva(URI u) {
        if (u.getPort() != -1) return u.getPort();
        return "https".equalsIgnoreCase(u.getScheme()) ? 443 : 80;
    }
}
