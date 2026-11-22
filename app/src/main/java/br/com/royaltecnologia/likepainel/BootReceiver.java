package br.com.royaltecnologia.likepainel;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Abre o painel ao ligar a TV. No Android 10+ exige SYSTEM_ALERT_WINDOW (ver README). */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String acao = intent == null ? null : intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(acao)
                || "android.intent.action.QUICKBOOT_POWERON".equals(acao)) {
            Intent abrir = new Intent(context, PainelActivity.class);
            abrir.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(abrir);
        }
    }
}
