# Rota Certa — Confirmação Antecipada de Entregas

Sistema desktop desenvolvido em **Java 21 + JavaFX 21** (sem CSS e 100% offline) para **confirmação antecipada de disponibilidade dos destinatários** em entregas realizadas por empresas locais de **Vitória da Conquista - BA**.

## Objetivo do Projeto
Reduzir tentativas frustradas de entrega, deslocamentos desnecessários e custos operacionais garantindo que o cliente confirme sua presença (ou reagende data e turno) antes da saída do entregador.

## Principais Funcionalidades
- **Empresas (Lojas):**
  - Cadastro e vínculo de clientes (por código `CL-XXXX`) e entregadores (por código `ENT-XXXX`);
  - Cadastro de encomendas com **data prevista** e **turno** (`Manhã`, `Tarde`, `Noite`);
  - Aprovação de reagendamentos solicitados pelos clientes;
  - Tela de **Expedição e Economia** com entregas agrupadas por **bairro e turno**, trava automática que bloqueia despacho de entregas não confirmadas (`EntregaNaoConfirmadaException`), envio para frota fixa ou publicação para entregadores autônomos;
  - Painel de indicadores mostrando **viagens desnecessárias evitadas**, **km não rodados à toa**, **economia estimada (R$)** e **taxa de sucesso**.
- **Clientes:**
  - Confirmação antecipada de presença com campo de observação (ex.: *"Deixar na portaria"*);
  - Reagendamento de data/turno ao informar indisponibilidade (evitando saída desnecessária do entregador);
  - Código de entrega (`RC-XXXX`) e consulta ao histórico de eventos da encomenda.
- **Entregadores:**
  - Lista de entregas organizadas por turno e bairro, exibindo endereço, telefone e observação do cliente;
  - Conclusão da entrega mediante validação do código `RC-XXXX` ou registro de **tentativa frustrada**;
  - Aba de **Entregas Abertas (Rota Certa)** para entregadores autônomos aceitarem entregas confirmadas.

## Conceitos de POO e Java Aplicados
- Herança e polimorfismo (`Usuario` -> `Empresa`, `Cliente`, `Entregador`)
- Encapsulamento e `enum` (`BairroConquista`, `TurnoEntrega`, `StatusEntrega`, `TipoVeiculo`, `PerfilUsuario`)
- Estruturas de dados básicas (`ArrayList` e `List`)
- Tratamento de exceções personalizadas (`UsuarioNaoEncontradoException`, `SenhaIncorretaException`, `CadastroDuplicadoException`, `EntregaNaoConfirmadaException`, `EntregadorIndisponivelException`)
- Persistência local em arquivos CSV (`dados_rotacerta/`)
- Interface gráfica em JavaFX + FXML puro (sem CSS)

## Como Executar

> Requisito: **JDK 21** e **Maven 3.8+**.

Se o terminal estiver usando Java 8 via SDKMAN, ative o Java 21 antes de abrir a interface:
```bash
sdk use java 21.0.13.1+2-tem
mvn javafx:run
```

Para rodar os testes automatizados:
```bash
mvn test
```

## Contas do Cenário Inicial (senha padrão: `123`)
- **Empresas:** `vitoria` (Papelaria Vitória — Centro), `kalunga` (Papelaria Kalunga — Candeias)
- **Entregadores:** `lucas`, `carla` (Vitória), `pedro`, `mariana` (Kalunga), `rafael` (Autônomo)
- **Clientes:** `ana` a `diego` (Kalunga), `eduarda` e `felipe` (Vitória), `gabriela` e `henrique` (ambas), `isabela` a `leonardo` (sem vínculo: códigos `CL-1009` a `CL-1012`)
