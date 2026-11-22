# Like Painel (Android TV)

Painel para rodar na TV de forma independente.

## 1. O que é
App simples para Android TV que mostra em tela cheia o painel `/tv` do sistema Like. A TV é pareada com um código de 6 dígitos gerado no Like e depois abre o painel sozinha, sem teclado nem mouse.

## 2. Como gerar o APK
Precisa de Java 17+ e do Android SDK (plataforma 34). Crie o arquivo `local.properties` com `sdk.dir=/caminho/do/android-sdk` e rode:

```
./gradlew test assembleDebug -PlikeUrlPadrao=https://exemplo.com.br
```

O `-PlikeUrlPadrao` é opcional: ele pré-preenche o endereço do Like na tela de pareamento. O APK sai em `app/build/outputs/apk/debug/app-debug.apk`.

No build debug o endereço pode ser `http://` (testes em rede local). No build release (`./gradlew assembleRelease`) só `https://` é aceito; o APK sai sem assinatura (`app-release-unsigned.apk`).

## 3. Instalação na TV
1. Na TV: Configurações > Sobre > clique 7 vezes em "Compilação" para ativar as Opções do desenvolvedor.
2. Em Opções do desenvolvedor, ative "Depuração USB" / "Depuração ADB" (e "Depuração de rede", se houver).
3. No computador, na mesma rede da TV:
```
adb connect IP_DA_TV:5555
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 4. Abrir sozinho ao ligar a TV
O Android 10 ou mais novo exige esta permissão para o app abrir sozinho:
```
adb shell appops set br.com.royaltecnologia.likepainel SYSTEM_ALERT_WINDOW allow
```

## 5. Tornar a tela inicial da TV
```
adb shell cmd package set-home-activity br.com.royaltecnologia.likepainel/.PainelActivity
```
Para desfazer, descubra o launcher original e defina-o de volta:
```
adb shell cmd package resolve-activity --brief -c android.intent.category.HOME -a android.intent.action.MAIN
adb shell cmd package set-home-activity <pacote/atividade do launcher original>
```
Anote o launcher original antes de mudar. Em algumas TVs Google TV o comando pode não ter efeito; nesse caso a abertura automática ao ligar (passo 4) é a reserva.

## 6. Pareamento
No Like: Ajustes > Gerais > Painéis de TV > Gerar código (só supervisor). Na TV, confira o endereço do Like, digite o código de 6 dígitos e escolha "Parear". O código expira; se der erro, gere outro.

## 7. Menu oculto
O botão Voltar não sai do painel. Para abrir o menu (Recarregar, Parear de novo, Abrir configurações da TV), aperte a tecla MENU do controle ou segure o botão central (OK) por cerca de 2 segundos.

## 8. Ligar e desligar automaticamente
Use o timer da própria TV, ou uma tomada inteligente com a TV configurada para "ligar ao receber energia".

## 9. Limitações e próximos passos
- O build debug é assinado com a chave de debug da máquina que o gerou. Ao trocar de máquina, desinstale o app (`adb uninstall br.com.royaltecnologia.likepainel`) antes de instalar de novo.
- Próximo passo: criar um keystore de release guardado fora do repositório e assinar o APK com ele.
- Se o painel avisar que o token não vale mais (`LikePainel.tokenInvalido()`), a TV volta sozinha para o pareamento.
