package br.com.royaltecnologia.likepainel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LikeLogicaTest {

    @Test
    public void normalizaRemovendoBarraFinalEEspacos() {
        assertEquals("https://exemplo.com.br", LikeLogica.normalizarBase("  https://exemplo.com.br/  ", false));
        assertEquals("https://exemplo.com.br", LikeLogica.normalizarBase("https://EXEMPLO.com.br///", false));
        assertEquals("https://exemplo.com.br:8443/like", LikeLogica.normalizarBase("https://exemplo.com.br:8443/like/", false));
    }

    @Test
    public void httpSoQuandoPermitido() {
        assertNull(LikeLogica.normalizarBase("http://192.168.0.10:3000", false));
        assertEquals("http://192.168.0.10:3000", LikeLogica.normalizarBase("http://192.168.0.10:3000/", true));
    }

    @Test
    public void rejeitaEntradasInvalidas() {
        assertNull(LikeLogica.normalizarBase(null, true));
        assertNull(LikeLogica.normalizarBase("", true));
        assertNull(LikeLogica.normalizarBase("exemplo.com.br", true));
        assertNull(LikeLogica.normalizarBase("ftp://exemplo.com.br", true));
        assertNull(LikeLogica.normalizarBase("https://", true));
        assertNull(LikeLogica.normalizarBase("javascript:alert(1)", true));
        assertNull(LikeLogica.normalizarBase("https://a b.com", true));
        assertNull(LikeLogica.normalizarBase("https://user:senha@exemplo.com.br", true));
        assertNull(LikeLogica.normalizarBase("https://exemplo.com.br/?x=1", true));
        assertNull(LikeLogica.normalizarBase("https://exemplo.com.br/#a", true));
    }

    @Test
    public void montaUrlDoPainelComTokenNoFragmento() {
        assertEquals("https://exemplo.com.br/tv#token=abc123", LikeLogica.urlPainel("https://exemplo.com.br", "abc123"));
        assertEquals("https://x.com/tv#token=a%26b%3Dc", LikeLogica.urlPainel("https://x.com", "a&b=c"));
    }

    @Test
    public void validaCodigoDeSeisDigitos() {
        assertTrue(LikeLogica.codigoValido("123456"));
        assertTrue(LikeLogica.codigoValido("000000"));
        assertFalse(LikeLogica.codigoValido("12345"));
        assertFalse(LikeLogica.codigoValido("1234567"));
        assertFalse(LikeLogica.codigoValido("12345a"));
        assertFalse(LikeLogica.codigoValido("12 456"));
        assertFalse(LikeLogica.codigoValido(""));
        assertFalse(LikeLogica.codigoValido(null));
    }

    @Test
    public void mapeiaStatusHttpParaMensagem() {
        String invalido = "Código inválido ou expirado. Gere outro no Like.";
        assertEquals(invalido, LikeLogica.mensagemErroHttp(400));
        assertEquals(invalido, LikeLogica.mensagemErroHttp(404));
        assertEquals("Muitas tentativas. Aguarde alguns minutos.", LikeLogica.mensagemErroHttp(429));
        assertEquals("Erro inesperado (HTTP 500).", LikeLogica.mensagemErroHttp(500));
        assertEquals("Erro inesperado (HTTP 403).", LikeLogica.mensagemErroHttp(403));
    }

    @Test
    public void mesmaOrigem() {
        String base = "https://exemplo.com.br";
        assertTrue(LikeLogica.mesmaOrigem(base, "https://exemplo.com.br/tv#token=x"));
        assertTrue(LikeLogica.mesmaOrigem(base, "https://exemplo.com.br:443/api"));
        assertTrue(LikeLogica.mesmaOrigem(base, "HTTPS://EXEMPLO.com.br/"));
        assertFalse(LikeLogica.mesmaOrigem(base, "http://exemplo.com.br/"));
        assertFalse(LikeLogica.mesmaOrigem(base, "https://exemplo.com.br:8443/"));
        assertFalse(LikeLogica.mesmaOrigem(base, "https://outro.com/"));
        assertFalse(LikeLogica.mesmaOrigem(base, "https://exemplo.com.br.evil.com/"));
        assertFalse(LikeLogica.mesmaOrigem(base, "javascript:alert(1)"));
        assertFalse(LikeLogica.mesmaOrigem(base, null));
    }

    @Test
    public void urlComecaComBase() {
        String base = "https://exemplo.com.br";
        assertTrue(LikeLogica.urlComecaComBase(base, "https://exemplo.com.br"));
        assertTrue(LikeLogica.urlComecaComBase(base, "https://exemplo.com.br/tv#token=x"));
        assertTrue(LikeLogica.urlComecaComBase(base, "https://exemplo.com.br?a=1"));
        assertFalse(LikeLogica.urlComecaComBase(base, "https://exemplo.com.br.evil.com/tv"));
        assertFalse(LikeLogica.urlComecaComBase(base, "https://outro.com/"));
        assertFalse(LikeLogica.urlComecaComBase(base, null));
        assertFalse(LikeLogica.urlComecaComBase(null, "https://x.com"));
    }
}
