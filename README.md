# Rota Certa

Sistema desktop offline em **Java 21** e **JavaFX 21** (Maven) para gestão de pedidos e roteirização de entregas em Vitória da Conquista - BA.

## Como Executar

Pré-requisitos: **JDK 21** e **Apache Maven 3.9+**.
Se estiver usando SDKMAN com outro Java padrão no terminal, ative o Java 21 antes de executar:
```bash
sdk use java 21.0.13.1+2-tem
```

Para executar o sistema:
```bash
mvn javafx:run
```

Para executar os testes unitários:
```bash
mvn test
```

## Estrutura do Projeto

- `src/main/java/com/rotacerta/model`: classes de domínio (`Usuario`, `Empresa`, `Cliente`, `Entregador`, `Encomenda`, `PontoMapa`, `Aresta`, `RotaEntregador`)
- `src/main/java/com/rotacerta/algorithm`: grafo com lista de adjacência (`GrafoConquista`), `AlgoritmoAStar`, `OtimizadorRota` (Vizinho Mais Próximo + 2-Opt) e `RoteirizadorMultiEntregador` (Sweep Algorithm)
- `src/main/java/com/rotacerta/service`: persistência local em CSV, carregamento do mapa e controle de sessão/usuários/encomendas
- `src/main/java/com/rotacerta/controller`: controllers das telas FXML
- `src/main/java/com/rotacerta/view`: renderização do mapa em Canvas, seletor de endereço e cores de rota
- `src/main/resources/com/rotacerta`: telas `.fxml` e mapa offline `vca_mapa.txt.gz`

## Cenário de Demonstração (senha padrão `123`)

Na primeira execução (ou clicando em **Carregar Cenário Demo** na tela inicial), o sistema cria:
- **Empresas:** `vitoria` (Papelaria Vitória - Centro) e `kalunga` (Papelaria Kalunga - Boulevard Shopping)
- **Entregadores:** `lucas` e `carla` (Vitória), `pedro` e `mariana` (Kalunga), e `rafael` (sem vínculo, aceita entregas publicadas no Rota Certa)
- **Clientes:** 4 na Kalunga (`ana`, `bruno`, `camila`, `diego`), 2 na Vitória (`eduarda`, `felipe`), 2 nas duas lojas (`gabriela`, `henrique`) e 4 sem vínculo (`CL-1009` a `CL-1012`) para teste de cadastro por código.
