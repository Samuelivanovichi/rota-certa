# Rota Certa — Sistema de Gerenciamento e Confirmação de Entregas

Aplicação desktop em **Java 21 + JavaFX 21** (sem CSS externo, apenas componentes JavaFX puros e persistência local em CSV) desenvolvida para a disciplina de **Algoritmos e Programação II (APII)** com foco no cenário de entregas locais em **Vitória da Conquista - BA**.

## Proposta e Limites do Projeto

O **Rota Certa** tem como objetivo reduzir tentativas de entrega malsucedidas por meio da **confirmação antecipada de disponibilidade** do destinatário, **autorização de terceiros**, **reagendamento integrado** e **validação da entrega por código exclusivo**.

- **Limites definidos:** o sistema **não** possui mapas, GPS, rastreamento em tempo real, geração de rotas, compras ou pagamentos.

## Perfis de Usuários e Telas Principais (5 Telas)

| Tela | Arquivo FXML | Perfil | Principais Funcionalidades |
| --- | --- | --- | --- |
| 01 | `TelaLoginCadastro.fxml` | Compartilhada | Login por e-mail/senha, recuperação de senha, cadastro com seleção obrigatória de perfil e acesso rápido de demonstração |
| 02 | `TelaUsuario.fxml` | Usuário (Cliente) | Lembretes/notificações, pedidos ativos com código `RC-XXXX` em destaque, confirmação de disponibilidade (`Disponível`, `Indisponível`, `Pendente`), solicitação de reagendamento, CRUD de pessoas autorizadas e histórico |
| 03 | `TelaEmpresaPedidos.fxml` | Empresa | Cadastro de novos pedidos com código automático, acompanhamento de todos os 9 status com filtros e badges coloridos, aprovação de reagendamento, reatribuição de entregador, envio para tentativa, histórico e gestão de clientes/entregadores |
| 04 | `TelaEmpresaIndicadores.fxml` | Empresa | Dashboard com filtro por período (`Todos`, `Hoje`, `7 dias`, `30 dias`), total de pedidos, concluídas vs. não realizadas, reagendados, % de sucesso, motivos mais frequentes de insucesso e desempenho individual por entregador |
| 05 | `TelaEntregador.fxml` | Entregador | Lista de pedidos atribuídos ordenada por prioridade/data, aviso visual de disponibilidade do cliente, lista completa de pessoas autorizadas, validação obrigatória do código para concluir entrega e registro de tentativa malsucedida com motivo |

## Estrutura do Projeto

```text
src/
├── main/
│   ├── java/com/rotacerta/
│   │   ├── Launcher.java
│   │   ├── RotaCertaApplication.java
│   │   ├── model/         # Entidades, enums, interfaces (IUsuario, IPedido) e repositórios CSV
│   │   ├── controller/    # ControleUsuario, ControlePedido, SessaoSistema, exceções próprias e 5 controllers
│   │   └── util/          # EstiloUi (JavaFX puro sem CSS) e MaskUtil
│   └── resources/com/rotacerta/
│       ├── TelaLoginCadastro.fxml
│       ├── TelaUsuario.fxml
│       ├── TelaEmpresaPedidos.fxml
│       ├── TelaEmpresaIndicadores.fxml
│       └── TelaEntregador.fxml
└── test/java/com/rotacerta/controller/
    └── SistemaEntregasTest.java
```

## Contas Prontas de Demonstração (senha padrão: `123`)

- **Usuário (Cliente):** `ana@email.com` (também `bruno@email.com`, `camila@email.com`, `diego@email.com`)
- **Empresa:** `vitoria@rotacerta.com` (Papelaria Vitória) e `kalunga@rotacerta.com` (Papelaria Kalunga)
- **Entregador:** `lucas@rotacerta.com` (também `carla@rotacerta.com`, `pedro@rotacerta.com`)

## Como Executar

```bash
# Rodar os testes automatizados
mvn clean test

# Executar a aplicação JavaFX
mvn javafx:run
```
