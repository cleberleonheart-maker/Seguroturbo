# Política de Privacidade — SeguroTurbo

**Última atualização:** 20 de dezembro de 2026

O **SeguroTurbo** é um aplicativo educacional de demonstração que reúne quatro módulos:
Segurança, Game Turbo, Benchmark e Saúde da bateria. Esta política explica, de forma
simples, o que o aplicativo faz com as informações do seu aparelho.

## Resumo

- O aplicativo **não coleta, não transmite e não compartilha** dados pessoais.
- Não há anúncios, rastreadores ou analytics. A única comunicação de rede é a
  **verificação de atualizações no GitHub** (sem enviar dados seus); a checagem
  automática em segundo plano é opcional e vem desligada por padrão.
- Todas as informações são lidas **no próprio aparelho** e usadas apenas para exibir
  o resultado na tela.

## Quais informações o app lê

Para funcionar, o SeguroTurbo consulta **no próprio dispositivo**, sem enviar para lugar nenhum:

- **Estado de segurança:** presença de root, bloqueio de tela ativo, serviços de
  acessibilidade ativos, permissão para instalar apps de fontes desconhecidas, opções de
  desenvolvedor e apps com permissões sensíveis (câmera, microfone, localização, SMS etc.).
- **Uso de permissões (AppOps):** estado real de uso de câmera, microfone, localização,
  SMS, contatos etc. pelos apps instalados.
- **Identificador do chip (SIM/ICCID):** somente quando você ativa a proteção contra
  troca de SIM; a referência fica guardada apenas no aparelho.
- **Informações de rede:** rede Wi‑Fi atual, redes salvas e (se você pedir) redes
  próximas, com o tipo de criptografia de cada uma — usado pelo verificador de
  Wi‑Fi seguro.
- **Bateria:** nível, status, saúde reportada pelo sistema, temperatura e contador de
  carga — usado pela aba Saúde da bateria.
- **Informações do aparelho:** fabricante, modelo, chipset, número de núcleos, memória RAM,
  armazenamento e versão do Android.
- **Lista de jogos instalados** (apps que o próprio sistema classifica como jogos) e seus ícones.
- **Armazenamento temporário (cache)** do próprio aplicativo, para a função de limpeza.

## Onde os dados ficam

- Todo o histórico de ações (varreduras, limpezas, benchmark e turbo) é salvo **apenas
  localmente**, em preferências do próprio app no aparelho.
- Você pode apagar esse histórico a qualquer momento dentro do aplicativo.
- Ao **exportar/compartilhar um relatório**, a imagem é criada e enviada somente para o
  aplicativo de compartilhamento que **você escolher**. O SeguroTurbo não envia nada por conta própria.

## Permissões

- **Notificações (`POST_NOTIFICATIONS`)**: opcional, usada somente se você ativar o
  "Lembrete de verificação" (e para o alerta de troca de SIM). Pode ser desativada a
  qualquer momento.
- **Telefone (`READ_PHONE_STATE`)**: opcional; pedida apenas quando você ativa a
  proteção contra troca de SIM, para ler o identificador do chip (ICCID) localmente.
  Sem ela, a proteção fica desativada.
- **Localização (`ACCESS_FINE_LOCATION`)**: pedida apenas em aparelhos com Android 12
  ou anterior, e apenas quando você usa o "Escanar" do verificador de Wi‑Fi seguro
  (o sistema exige a localização para mostrar o nome das redes). Não é usada no
  Android 13 ou superior.
- **Dispositivos próximos (`NEARBY_WIFI_DEVICES`)**: Android 13 ou superior; permissão
  normal (sem diálogo), usada só pelo scan do verificador de Wi‑Fi seguro.
- As demais permissões (rede, notificação de política de não perturbe, sobreposição de
  tela etc.) já existiam nas versões anteriores e seguem com as mesmas finalidades.

## Crianças

O aplicativo não coleta dados de ninguém, incluindo crianças.

## Alterações

Esta política pode ser atualizada junto com novas versões do aplicativo.

## Contato

Este é um projeto educacional. Para dúvidas, use o repositório/projeto de origem.
