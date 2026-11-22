package br.com.royaltecnologia.likepainel;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class PareamentoActivity extends Activity {

    private EditText campoEndereco;
    private EditText campoCodigo;
    private Button botaoParear;
    private TextView textoStatus;
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pareamento);
        campoEndereco = findViewById(R.id.campoEndereco);
        campoCodigo = findViewById(R.id.campoCodigo);
        botaoParear = findViewById(R.id.botaoParear);
        textoStatus = findViewById(R.id.textoStatus);

        String salva = Prefs.base(this);
        campoEndereco.setText(salva != null ? salva : BuildConfig.LIKE_URL_PADRAO);
        campoCodigo.requestFocus();

        botaoParear.setOnClickListener(v -> parear());
        campoCodigo.setOnEditorActionListener((v, acao, ev) -> {
            if (acao == EditorInfo.IME_ACTION_DONE) {
                parear();
                return true;
            }
            return false;
        });
    }

    /** Modo quiosque: sem token, Voltar não deve sair da tela de pareamento. */
    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
    }

    private void parear() {
        String base = LikeLogica.normalizarBase(campoEndereco.getText().toString(), BuildConfig.DEBUG);
        if (base == null) {
            mostrarErro(getString(BuildConfig.DEBUG ? R.string.erro_url_debug : R.string.erro_url_https));
            campoEndereco.requestFocus();
            return;
        }
        String codigo = campoCodigo.getText().toString().trim();
        if (!LikeLogica.codigoValido(codigo)) {
            mostrarErro(getString(R.string.erro_codigo));
            campoCodigo.requestFocus();
            return;
        }
        botaoParear.setEnabled(false);
        textoStatus.setTextColor(getColor(R.color.texto));
        textoStatus.setText(R.string.status_conectando);
        new Thread(() -> chamarApi(base, codigo), "like-parear").start();
    }

    private void chamarApi(String base, String codigo) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(base + "/api/tv/parear").openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Accept", "application/json");
            conn.setDoOutput(true);
            byte[] corpo = new JSONObject().put("codigo", codigo).toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(corpo);
            }
            int status = conn.getResponseCode();
            if (status != 200) {
                String msg = LikeLogica.mensagemErroHttp(status);
                ui.post(() -> falha(msg));
                return;
            }
            String json = lerTudo(conn.getInputStream());
            String token = new JSONObject(json).optString("token", "");
            if (token.isEmpty()) {
                ui.post(() -> falha(LikeLogica.mensagemErroHttp(status)));
                return;
            }
            ui.post(() -> sucesso(base, token));
        } catch (IOException e) {
            ui.post(() -> falha(getString(R.string.erro_rede)));
        } catch (Exception e) {
            // JSON malformado ou resposta fora do contrato.
            ui.post(() -> falha(getString(R.string.erro_rede)));
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String lerTudo(InputStream in) throws IOException {
        try (InputStream is = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[2048];
            int n;
            while ((n = is.read(buf)) > 0 && out.size() < 65536) out.write(buf, 0, n);
            return out.toString("UTF-8");
        }
    }

    private void sucesso(String base, String token) {
        if (isFinishing() || isDestroyed()) return;
        Prefs.salvar(this, base, token);
        Intent i = new Intent(this, PainelActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i);
        finish();
    }

    private void falha(String mensagem) {
        if (isFinishing() || isDestroyed()) return;
        botaoParear.setEnabled(true);
        mostrarErro(mensagem);
    }

    private void mostrarErro(String mensagem) {
        textoStatus.setTextColor(getColor(R.color.erro));
        textoStatus.setText(mensagem);
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
