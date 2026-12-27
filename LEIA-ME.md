# Jhônata Game Turbo Boosting (Android 10+)

## Gerar o APK e publicar atualizações
1. Crie um repositório PÚBLICO no GitHub e envie o conteúdo desta pasta para o branch `main` (inclusive `.github`).
2. Settings > Secrets and variables > Actions: crie `KEYSTORE_B64` e `KEYSTORE_PASSWORD` com os valores de `CHAVE-SECRETA.txt`.
3. Aba Actions > APK > Run workflow. O APK sai em Releases como `JhonataGameTurbo.apk`.
4. Atualizar: envie as mudanças para `main`. Cada execução publica uma versão nova e o app avisa.
Guarde `CHAVE-SECRETA.txt` fora do repositório. Sem a mesma chave, o celular recusa a atualização.

## Instalar
1. Abra o APK no celular e permita "instalar apps desconhecidos".
2. No app, abra PERMISSÕES e conceda o que for usar.
3. Android 13+: se a sobreposição ou o acesso de uso aparecerem bloqueados ("configuração restrita"),
   vá em Informações do app > menu ⋮ > Permitir configurações restritas.

## Permissões
| Permissão | Uso |
|---|---|
| SYSTEM_ALERT_WINDOW | painel flutuante |
| FOREGROUND_SERVICE, _SPECIAL_USE, _MEDIA_PROJECTION | manter painel e captura |
| POST_NOTIFICATIONS | notificação com botão de encerrar |
| PACKAGE_USAGE_STATS | recolher o painel ao sair do jogo |
| ACCESS_NOTIFICATION_POLICY | não perturbe |
| WRITE_SETTINGS | brilho |
| INTERNET | consultar e baixar atualização no GitHub |
| REQUEST_INSTALL_PACKAGES | instalar a atualização, com confirmação do sistema |
A internet é usada só para atualizar; o GitHub vê o IP do aparelho como em qualquer download.

## Limites do Android (não são botões falsos, só não existem para app comum)
- FPS real do Free Fire: indisponível sem root/ADB. O gráfico mede só este app.
- Temperatura: é a da bateria, não a da CPU.
- Não há como liberar RAM ou fechar outros apps de verdade (Android 14+ restringe).
- Gravação de tela sai sem áudio.
- Para publicar na Play Store seria preciso justificar o foreground service specialUse.

## Relatório de testes
| Item | Estado |
|---|---|
| Regras puras (`tests/LogicTest.java`) | executado com javac, passou |
| Sintaxe dos XML | verificada |
| Sintaxe Java | verificada pelo parser do javac |
| Compilação Android / APK | NÃO executada (sem SDK) |
| Testes em aparelho | NÃO executados |

### Roteiro no aparelho
1. Biblioteca mostra o Free Fire no topo; INICIAR JOGO abre o jogo com o painel.
2. Arrastar, abrir, minimizar, compacto, fechar.
3. Sair do jogo: o painel recolhe e continua na tela. Só fecha pelo X (2 toques) ou pela notificação; aí brilho e Não perturbe voltam.
3b. Partida de 30 min ou mais; girar a tela; trocar de app e voltar. Se sumir, copie o registro em Permissões.
4. Captura e gravação aparecem na Galeria.
5. Girar a tela com o painel aberto.
6. Criar, editar, duplicar, excluir perfil; reabrir o app e conferir.
7. Publicar duas versões e atualizar da primeira para a segunda pelo botão.
