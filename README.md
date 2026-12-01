# Rota Certa — Sistema de Gerenciamento e Confirmação de Entregas

Aplicação desktop em **Java 21 + JavaFX 21** (sem CSS externo, apenas componentes JavaFX puros e persistência local em arquivos `.ser`) desenvolvida para a disciplina de **Algoritmos e Programação II (APII)** com foco em entregas locais em **Vitória da Conquista - BA**.

## Proposta e Limites
O **Rota Certa** reduz tentativas de entrega sem sucesso por meio da **confirmação antecipada de disponibilidade**, **autorização de terceiros**, **reagendamento** e **validação da entrega por código exclusivo**.
- **Limites:** o sistema não possui mapas, GPS, rastreamento em tempo real, geração de rotas, compras ou pagamentos.

## As 5 Telas Principais
1. `TelaLoginCadastro.fxml` (Compartilhada): login, recuperação de senha, cadastro com seleção de perfil e acesso rápido demo.
2. `TelaUsuario.fxml` (Cliente): lembretes, pedidos ativos com código `RC-XXXX`, confirmação de disponibilidade (`Disponível`, `Indisponível`, `Pendente`), reagendamento, CRUD de pessoas autorizadas e histórico.
3. `TelaEmpresaPedidos.fxml` (Empresa): cadastro de pedidos, filtros por status com badges, aprovação de reagendamentos, envio para tentativa, reatribuição de entregador e gestão de clientes/entregadores.
4. `TelaEmpresaIndicadores.fxml` (Empresa): dashboard por período com total de pedidos, concluídas vs. não realizadas, reagendados, taxa de sucesso, motivos mais frequentes de insucesso e desempenho por entregador.
5. `TelaEntregador.fxml` (Entregador): lista de pedidos atribuídos, aviso de disponibilidade do cliente, pessoas autorizadas, validação obrigatória do código e registro de tentativa malsucedida.

## Contas Demo (senha: `123`)
- **Cliente:** `ana@email.com` (`bruno@email.com`, `camila@email.com`, `diego@email.com`)
- **Empresa:** `vitoria@rotacerta.com` e `kalunga@rotacerta.com`
- **Entregador:** `lucas@rotacerta.com` (`carla@rotacerta.com`, `pedro@rotacerta.com`)

## Como Executar
```bash
mvn clean test
mvn javafx:run
```
