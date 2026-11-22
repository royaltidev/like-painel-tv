package br.com.royaltecnologia.likepainel;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.TextView;

/** Tela principal: WebView em tela cheia com o painel do Like (também é a atividade HOME). */
public class PainelActivity extends Activity {

    private static final long RECARGA_MS = 30_000L;
    private static final long OK_LONGO_MS = 2_000L;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private WebView webView;
    private TextView sobreposicao;
    private String base;
    private boolean erroNaPagina;
    private boolean menuAberto;

    private final Runnable recarregar = new Runnable() {
        @Override
        public void run() {
            carregar();
        }
    };
    private final Runnable abrirMenu = this::mostrarMenu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        FrameLayout raiz = new FrameLayout(this);
        raiz.setBackgroundColor(Color.BLACK);

        webView = new WebView(this);
        raiz.addView(webView, new FrameLayout.LayoutParams(-1, -1));

        sobreposicao = new TextView(this);
        sobreposicao.setText(R.string.sem_conexao);
        sobreposicao.setTextColor(Color.WHITE);
        sobreposicao.setTextSize(32);
        sobreposicao.setGravity(Gravity.CENTER);
        sobreposicao.setBackgroundColor(getColor(R.color.sobreposicao));
        sobreposicao.setVisibility(View.GONE);
        raiz.addView(sobreposicao, new FrameLayout.LayoutParams(-1, -1));
        setContentView(raiz);

        configurarWebView();
        esconderBarras();
    }

    private void configurarWebView() {
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        webView.setBackgroundColor(Color.BLACK);
        webView.addJavascriptInterface(new Ponte(), "LikePainel");
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                return !LikeLogica.mesmaOrigem(base, req.getUrl().toString());
            }

            @Override
            public void onPageStarted(WebView v, String url, android.graphics.Bitmap icone) {
                erroNaPagina = false;
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                if (!erroNaPagina) {
                    sobreposicao.setVisibility(View.GONE);
                    ui.removeCallbacks(recarregar);
                }
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest req, WebResourceError err) {
                if (req.isForMainFrame()) falhaDeCarga();
            }

            @Override
            public void onReceivedHttpError(WebView v, WebResourceRequest req, WebResourceResponse r) {
                if (req.isForMainFrame() && r.getStatusCode() >= 500) falhaDeCarga();
            }
        });
    }

    private void falhaDeCarga() {
        erroNaPagina = true;
        sobreposicao.setVisibility(View.VISIBLE);
        ui.removeCallbacks(recarregar);
        ui.postDelayed(recarregar, RECARGA_MS);
    }

    private void carregar() {
        String token = Prefs.token(this);
        if (base == null || token == null) return;
        webView.loadUrl(LikeLogica.urlPainel(base, token));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!Prefs.temToken(this)) {
            irParaPareamento();
            return;
        }
        String baseSalva = Prefs.base(this);
        // Só recarrega quando a base mudou ou nada foi carregado; evita reiniciar o painel a cada retorno.
        if (!baseSalva.equals(base) || webView.getUrl() == null) {
            base = baseSalva;
            carregar();
        }
        webView.onResume();
    }

    @Override
    protected void onPause() {
        webView.onPause();
        ui.removeCallbacks(abrirMenu);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacksAndMessages(null);
        webView.removeJavascriptInterface("LikePainel");
        webView.destroy();
        super.onDestroy();
    }

    private void irParaPareamento() {
        ui.removeCallbacks(recarregar);
        startActivity(new Intent(this, PareamentoActivity.class));
    }

    private void apagarTokenEPedirPareamento() {
        Prefs.apagarToken(this);
        base = null;
        webView.loadUrl("about:blank");
        irParaPareamento();
    }

    @Override
    public void onWindowFocusChanged(boolean temFoco) {
        super.onWindowFocusChanged(temFoco);
        if (temFoco) esconderBarras();
    }

    @SuppressWarnings("deprecation")
    private void esconderBarras() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    /** Modo quiosque: Voltar não sai do painel. */
    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        if (k == KeyEvent.KEYCODE_MENU) {
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) mostrarMenu();
            return true;
        }
        if (k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER) {
            // Segurar OK ~2 s abre o menu; o clique normal continua chegando ao WebView.
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
                ui.postDelayed(abrirMenu, OK_LONGO_MS);
            } else if (e.getAction() == KeyEvent.ACTION_UP) {
                ui.removeCallbacks(abrirMenu);
            }
        }
        return super.dispatchKeyEvent(e);
    }

    private void mostrarMenu() {
        if (menuAberto || isFinishing()) return;
        menuAberto = true;
        String[] itens = {
                getString(R.string.menu_recarregar),
                getString(R.string.menu_parear),
                getString(R.string.menu_config_tv),
                getString(R.string.menu_cancelar)
        };
        new AlertDialog.Builder(this)
                .setTitle(R.string.menu_titulo)
                .setItems(itens, (d, which) -> {
                    if (which == 0) {
                        carregar();
                    } else if (which == 1) {
                        apagarTokenEPedirPareamento();
                    } else if (which == 2) {
                        abrirConfiguracoesDaTv();
                    }
                })
                .setOnDismissListener(d -> menuAberto = false)
                .show();
    }

    private void abrirConfiguracoesDaTv() {
        try {
            startActivity(new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException ignorado) {
            // TV sem tela de configurações acessível: nada a fazer.
        }
    }

    /** Ponte JS mínima: o painel avisa que o token não vale mais. */
    private final class Ponte {
        @JavascriptInterface
        public void tokenInvalido() {
            runOnUiThread(() -> {
                if (isFinishing() || base == null) return;
                String atual = webView.getUrl();
                if (!LikeLogica.urlComecaComBase(base, atual)) return;
                apagarTokenEPedirPareamento();
            });
        }
    }
}
