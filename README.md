# Rota Certa

Trabalho da disciplina de Algoritmos e Programação II (UESB - Vitória da Conquista) feito em Java com JavaFX.

O sistema serve para organizar entregas de empresas locais e evitar viagens perdidas quando não tem ninguém em casa. O cliente confirma se vai estar disponível para receber (ou informa que está indisponível e já sugere outra data), pode cadastrar outras pessoas autorizadas a receber e recebe um código único para repassar ao entregador na hora da entrega.

## O que o sistema tem
- **Tela de Login e Cadastro:** entra como Cliente, Empresa ou Entregador, tem recuperação de senha e botões de acesso rápido para testar.
- **Tela do Cliente:** lista de pedidos ativos com o código da entrega, botões de Disponível e Indisponível (com motivos e reagendamento), cadastro de pessoas autorizadas e histórico.
- **Tela da Empresa:** cadastro de novos pedidos (respeitando o limite de entregas de cada entregador), acompanhamento dos status, aprovação de reagendamentos, reatribuição de entregador, cadastro de clientes/entregadores e aba de indicadores.
- **Tela do Entregador:** lista dos pedidos atribuídos (sem mostrar o código do cliente), opção de confirmar ou liberar a entrega, lista de pessoas autorizadas, validação do código para concluir e registro de tentativa malsucedida.

## O que precisa para rodar
- Java 17 ou Java 21
- Maven

## Como executar
```bash
mvn clean install
mvn javafx:run
```

Para rodar os testes:
```bash
mvn test
```

## Logins de teste (senha: 123)
- Cliente: `ana@email.com`, `bruno@email.com`, `camila@email.com`, `diego@email.com`
- Empresa: `vitoria@rotacerta.com`, `kalunga@rotacerta.com`
- Entregador: `lucas@rotacerta.com`, `carla@rotacerta.com`, `pedro@rotacerta.com`
