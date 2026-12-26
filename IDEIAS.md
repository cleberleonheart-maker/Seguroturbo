# Ideias futuras

Lista de ideias para o SeguroTurbo, agrupadas por tema. É o backlog do que ainda
**falta fazer**; o que já foi implementado está listado na seção **Feito**, no fim.

## Segurança (mais checagens reais)

- [x] **Auditoria de permissões** (v1.22): tela detalhada de quais apps têm acesso a
      câmera, microfone, SMS, localização etc.
- [x] **Root/SELinux/bootloader** (v1.23): detecção ampliada de root, estado do SELinux
      (Enforcing/Permissive) e indícios de bootloader desbloqueado, com explicações.
- [x] **Play Integrity**: checar a integridade do dispositivo (quando integrável).
- [x] **Detector de stalkerware/ratware** (v1.31): compara os pacotes instalados com
      uma lista local de apps espiões conhecidos e sinaliza combinações incomuns de
      permissões (SMS + localização + contatos/microfone); só usa PackageManager, sem
      permissão extra e sem enviar dados.
- [x] **Perfil de risco por app** (v1.33): cruza `INTERNET` + permissões sensíveis e
      destaca os apps que combinam as duas coisas, sem coletar nada.
- [x] **Alertas temporais de segurança** (v1.31): avisar quando o patch de segurança do
      sistema estiver desatualizado há mais de X meses.
- [x] **Verificador de senhas vazadas (offline)** (v1.31): dicionário local, sem enviar
      nada pela rede — alinhado ao "sem coleta de dados".
- [x] **Inventário exportável de apps + permissões** (v1.32): gera CSV (`InventarioCsv.kt`,
      reaproveitando `RelatorioCsv.kt`) com os apps visíveis e seus grupos de permissão
      sensível, tudo offline.
- [x] **Alerta de troca de SIM** (v1.38): guarda a referência do chip (ICCID) e avisa
      (notificação + alerta no scan) quando ele é trocado — anti-roubo. A referência
      fica só no aparelho.
- [x] **Auditoria de uso de permissões (AppOps)** (v1.38): mostra o que o sistema
      permite **agora** (câmera, microfone, localização, SMS…), incluindo os usos
      bloqueados ou ignorados na hora (`AuditoriaUsoAppOps.kt`).
- [x] **Verificador de Wi‑Fi seguro** (v1.38): classifica a criptografia da rede atual,
      das salvas e das próximas (`WifiSeguroChecker.kt`); alerta redes abertas e WEP.

## Desempenho / Game Turbo

- [x] **Limpeza de RAM** (v1.24): encerrar apps escolhidos pelo usuário em segundo
      plano, com indicador de uso de memória.
- [x] **Bloqueio de tela (screen pinning)** ao iniciar um jogo (v1.28).
- [x] **Silenciar só mídia** durante o jogo (v1.29): baixa o volume de músicas e
      vídeos no Modo Jogo, sem afetar chamadas, alarmes e notificações.
- [x] **Perfil por jogo** (v1.30): salvar perfil de desempenho, Não Perturbe e trava de
      tela por app de jogo, em vez de uma configuração global.
- [x] **Auto-limpeza de RAM ao abrir o jogo** (v1.30): disparar a limpeza automaticamente
      quando o Modo Jogo liga (gancho no `GerenciadorRam.kt`).
- [x] **Turbo agendado** (v1.31): ativar o Modo Jogo automaticamente em horários definidos.
- [x] **Modo "Sessão de foco"** (v1.31): timer estilo Pomodoro ligado ao Não Perturbe.

## Benchmark

- [x] **Teste de rede** (v1.25): velocidade de download e latência.
- [x] **Teste de tela/touch** (v1.26): resposta ao toque e multitouch.
- [x] **Monitor de FPS contínuo** (v1.30): overlay em tempo real reaproveitando a barra flutuante.
- [x] **Monitor de rede em tempo real** (v1.30): velocidade up/down na barra flutuante.
- [x] **Teste de consumo de bateria** (v1.31): mede a drenagem em X minutos por perfil.
- [x] **Comparação com médias de referência** (v1.31): comparar a nota com faixas por
      classe de aparelho, além do histórico local.

## Produto / UX

- [x] **Perfis de uso** (v1.30): presets **"Gamer"**, **"Casual"**, **"Bateria"** e
      **"Segurança máxima"** que aplicam várias preferências de uma vez (perfil de
      desempenho, Não Perturbe, trava de tela, nível de alerta). Totalmente local, sem
      conta nem nuvem — mantém o "sem coleta de dados".
- [x] **Perfil de dispositivo** (v1.34): detecção read-only de work profile / Device
      Owner (aparelho gerenciado) na aba Segurança.
- [x] **Widgets adicionais**: mais atalhos na tela inicial (score de segurança, limpeza
      de RAM com um toque).
- [x] **Atalhos dinâmicos** (v1.34): long-press no ícone → "Escanear", "Limpar RAM",
      "Testar rede".
- [x] **Modo escuro AMOLED** (v1.34): preto puro para economizar bateria em telas OLED.
- [x] **Tema HyperGlass**: paleta azul-vidro com superfícies translúcidas.
- [x] **Filtro de alertas por categoria** (v1.34) na tela de Segurança.
- [x] **Aba Saúde da bateria** (v1.38): estado atual, saúde reportada pelo sistema,
      temperatura, histórico de picos de calor e dicas de conservação (`SaudeBateria.kt`,
      `ui/bateria/`). O Android não expõe ciclos de carga publicamente, então a
      avaliação combina saúde reportada + picos de temperatura — sem inventar números.

## Qualidade / engenharia

- [x] **Testes instrumentados** (Compose UI) para os fluxos principais (v1.27).
- [x] **Baseline Profiles** por módulo, para abertura ainda mais rápida.
- [x] **Publicação automática do repo F-Droid no CI** (v1.31): workflow
      `.github/workflows/publicar-repo-fdroid.yml` regenera o índice assinado e publica
      no GitHub Pages logo após a release, fechando o ciclo sem passo manual.
- [x] **Migrar SharedPreferences → DataStore** (v1.31): manter os 3 stores, mais robustos.
- [x] **Testes de snapshot Compose** (v1.31): Paparazzi/Roborazzi nos fluxos já testados.

## Distribuição / projeto

- [x] **Screenshots reais + feature graphic** na ficha F-Droid.
- [x] **Página de changelog** no GitHub Pages do repositório F-Droid.
- [ ] **Reabrir o MR oficial do F-Droid** (a partir de 16/01/2027, com o template
      de "New app").

## Novas propostas (v1.38+)

- [ ] **Auditoria de certificados de usuário**: ~~listar as CAs adicionadas pelo
      usuário ao trust store~~ — **inviável com APIs públicas**: o Android não
      expõe a lista de CAs de usuário para apps comuns (só a UI de Configurações).
      Fica registrado para reavaliar se surgir API pública.
- [x] **Monitor de apps novos por scan** (v1.38): snapshot dos pacotes visíveis a
      cada varredura (`MonitorAppsNovos.kt`); quando aparece app instalado desde
      o último scan, o alerta aparece no resultado (risco MÉDIO se já tiver
      permissão sensível concedida, BAIXO caso contrário). Primeiro scan só
      registra a base, sem alarme. Tudo offline, sem permissão extra.
- [x] **Detectar apps duplicados/clones** (v1.40): mesmo nome exibido com pacotes
      diferentes + containers de app paralelo conhecidos; sinaliza existência de
      outro perfil de usuário (limitação: API pública não enumera pacotes do
      work profile). `AppsDuplicados.kt` + alerta no `SecurityScanner`.
- [x] **Kill switch de permissões** (v1.40): botão "Revogar permissões" por app na
      auditoria, abrindo a tela pública de detalhes do app (Configurações >
      App > Permissões). `AcoesSistema.abrirPermissoesApp()`.
- [x] **Tempo estimado restante/carregamento** (v1.38): na aba Saúde da bateria,
      estimativa honesta a partir do contador de carga (`BATTERY_PROPERTY_CHARGE_COUNTER`)
      e da corrente média (`BATTERY_PROPERTY_CURRENT_AVERAGE`) do sistema — o
      Android não tem API pública de "tempo restante", então calculamos e
      descartamos valores absurdos em vez de inventar número (`SaudeBateria.estimarTempoMinutos`).
- [x] **Alerta de limite de carga (80/90%)** (v1.39): receiver do broadcast sticky
      `ACTION_BATTERY_CHANGED` (registrado em `SeguroTurboApp.onCreate`) avisa uma
      vez por ciclo de carga ao atingir o limite escolhido na aba Saúde da bateria
      (`LimiteCarga.kt` com a regra pura + testes). Se o sistema matar o processo,
      a avaliação volta no próximo lançamento do app.
- [x] **Ping ao vivo na barra flutuante** (v1.40): latência TCP (mediana) + tráfego
      ↓/↑ exibidos na barra do Game Turbo; monitores de rede/FPS que estavam sem
      ligação na UI foram religados (`ServicoBarraJogo` + `BarraJogo`).
- [x] **Teste de throttling térmico** (v1.40): carga contínua de CPU em janelas,
      mede queda de desempenho e temperatura (sensor da bateria). `BenchmarkTermico.kt`.
- [x] **Mais idiomas** (v1.40): alemão e italiano (values-de/values-it + fastlane
      de-DE/it-IT). Base copiada do inglês com termos-chave traduzidos.
- [x] **Auditoria TalkBack** (v1.40, parcial): rótulos acessíveis/contentDescription
      e alvo >=48dp nos botões da barra flutuante; ícone da splash com descrição.
      (Demais telas já usavam textos/ícones com rótulo na maior parte; revisão completa segue oportunista.)
- [x] **Metadata F-Droid traduzida** (v1.40): summary/description em pt-BR, es-ES,
      fr-FR, de-DE, it-IT em `fdroid/metadata/com.seguraturbo.app/`.
- [x] **Quick Settings tile** (v1.39): `TileService` para "Escanear" e "Limpar RAM"
      na barra de notificações (`TileEscanear.kt`, `TileLimparRam.kt`), reusando o
      contrato dos atalhos do ícone (extras "tela"/"acao" já consumidos pelas telas).
- [x] **Upload no teste de rede** (v1.38): `BenchmarkRede.kt` agora mede também
      upload (POST de 1 MB ao endpoint `__up` do Cloudflare, com limite de 8 s;
      conexões mais lentas que o limite devolvem "não foi possível medir" em vez
      de número enviesado).
- [ ] **Teste de throttling térmico**: carga contínua na CPU medindo queda de
      performance + temperatura.
- [ ] **Ping ao vivo na barra flutuante**: latência em jogos online na barra do
      Game Turbo (já mostra rede up/down).
- [ ] **Mais idiomas** (alemão, italiano): strings já em pt/en/es/fr.
- [ ] **Auditoria TalkBack**: checar labels de acessibilidade nas telas principais.
- [ ] **Metadata F-Droid traduzida** (pt/en/es/fr) na ficha do repositório.

## Feito

- [x] **Update checker** (v1.7): avisa quando há release nova no GitHub.
- [x] **Não Perturbe automático** no Game Turbo (v1.8).
- [x] **Patch de segurança** e **Google Play Protect** no scan (v1.8).
- [x] **Auto-update no app** (v1.9): baixa e instala a nova versão sem abrir o navegador.
- [x] **Onboarding** no primeiro uso (v1.10).
- [x] **Testes unitários** de versões/patch e **lint no CI** (v1.10).
- [x] **Checagem de Wi‑Fi/VPN/DNS** na Segurança (v1.11).
- [x] **Perfis de desempenho** Economia/Equilibrado/Turbo (v1.11).
- [x] **Monitor térmico** da bateria no Game Turbo (v1.12).
- [x] **Tempo de bloqueio automático** da tela no scan (v1.12).
- [x] **Exportar histórico em CSV** (v1.12).
- [x] **Sideload**: apps instalados fora da loja (v1.13).
- [x] **Assinatura do app** SHA‑256 nas configurações (v1.13).
- [x] **Tema automático** (seguir o sistema) (v1.14).
- [x] **Comparação local** de benchmark: média e ranking (v1.14).
- [x] **Espanhol** nas strings do app (v1.15).
- [x] **Cobertura de testes no CI** com JaCoCo (v1.15).
- [x] **Backup/restauração** das preferências e do histórico (v1.16).
- [x] **Checagem periódica de atualização** em segundo plano (WorkManager) (v1.16).
- [x] **Espanhol e francês** nas strings — app em pt/en/es/fr (v1.15–v1.17).
- [x] **Changelog / Novidades** (novo + correções) mostrado ao atualizar (v1.18).
- [x] **Auto-update mais robusto**: segue redirecionamentos e abre o navegador como reserva (v1.18).
- [x] **Compartilhar o gráfico** de evolução das pontuações (v1.19).
- [x] **Barra flutuante** do Game Turbo sobre o jogo (v1.20).
- [x] **Auditoria de permissões** por app (câmera, microfone, etc.) (v1.22).
- [x] **Integridade do sistema**: root, SELinux e bootloader (v1.23).
- [x] **Limpeza de RAM**: encerrar apps escolhidos (v1.24).
- [x] **Teste de rede**: latência e download (v1.25).
- [x] **Teste de tela/touch**: resposta ao toque e multitouch (v1.26).
- [x] **Testes instrumentados** (Compose UI) dos fluxos principais (v1.27).
- [x] **Bloqueio de tela** (screen pinning) ao iniciar um jogo (v1.28).
- [x] **Silenciar só mídia** no Modo Jogo (v1.29).
- [x] **Perfis de uso** (Gamer/Casual/Bateria/Segurança máxima) (v1.30).
- [x] **Detector de stalkerware** (v1.31).
- [x] **Inventário exportável de apps + permissões** (v1.32).
- [x] **Perfil de risco por app** (v1.33): nível alto/médio/baixo cruzando internet e
      permissões sensíveis, com resumo no cartão e ordenação por risco no diálogo.
- [x] **Tema AMOLED, filtro de alertas, perfil de dispositivo e atalhos no ícone** (v1.34).
- [x] **Proteção contra troca de SIM, auditoria de uso (AppOps), verificador de Wi‑Fi
      seguro e aba Saúde da bateria** (v1.38).
- [x] **Tempo estimado de bateria** (v1.38): restante/até carregar na aba Saúde da
      bateria, com estimativa honesta a partir dos dados do sistema.
- [x] **Upload no teste de rede** (v1.38): latência + download + upload no cartão
      de rede do Benchmark.
- [x] **Monitor de apps novos entre scans** (v1.38): retrato de pacotes a cada
      varredura e alerta único quando algo é instalado no meio do caminho.
- [x] **Quick Settings tile** (v1.39): escanear e limpar RAM pela barra de
      notificações, sem abrir o app primeiro.
- [x] **Alerta de limite de carga** (v1.39): notificação única ao carregar até
      80%/90% (escolhido pelo usuário), com reset automático a cada ciclo.

## Novas ideias (propostas)

- [x] **Widget da tela inicial** (v1.36): widget para escanear rápido, limpar RAM, ligar/desligar Game Turbo direto da home.
- [x] **Atalho por app para perfis** (v1.36): abrir diretamente o perfil do jogo escolhido pelo app launcher (shortcuts).
- [x] **Modo "Economia" automático** (v1.36): ativar perfis de economia com base em bateria baixa/temperatura.
- [x] **Histórico de limpezas de RAM** (v1.36): registrar quando e quais apps foram encerrados, com contador.
- [x] **Exportar relatório completo (ZIP)** (v1.36): gerar ZIP com inventário CSV, histórico, logs e configurações (tudo offline).
- [x] **Tema dinâmico Material You** (v1.36): suporte a cores dinâmicas (Android 12+) com opção para desativar.
- [x] **Modo "Não incomodar" agendado** (v1.36): ligar DND em horários/períodos além do Game Turbo.
- [x] **Verificador de apps com acessibilidade** (v1.36): listar apps com `BIND_ACCESSIBILITY_SERVICE` (requer atenção) e explicar riscos.
- [x] **Backup/restore de configurações** (v1.36): exportar/importar preferências JSON local (sem nuvem).
- [x] **Métricas de sessão Game Turbo** (v1.36): tempo em jogo, limpezas, ativação/desativação por sessão.
- [x] **Verificador de senhas vazadas com dicionário offline** (v1.37): hash SHA-1 calculado no
      aparelho e comparado com uma lista local de senhas comprometidas; exposto na tela de Segurança.
- [x] **Economia automática que restaura o estado completo** (v1.37): ao voltar da bateria baixa,
      cada ajuste (inclusive os ajustados pelo usuário depois) volta ao valor original.
- [x] **Relatórios em segundo plano** (v1.37): PDF, imagem e CSV gerados fora da main thread, com
      aviso ao usuário quando o compartilhamento falha.
- [x] **Classificação de aparelho na escala real do benchmark** (v1.37): faixas corrigidas para
      acompanhar a soma das métricas (antes tudo caía em "Topo").
