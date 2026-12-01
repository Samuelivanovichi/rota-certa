# Rota Certa — Gestão e Roteirização de Entregas

Aplicação desktop **100% offline** desenvolvida em **Java 21 + JavaFX 21 (Maven)** voltada para pequenas empresas e comércios locais de **Vitória da Conquista - BA**.

---

## Como Executar

Pré-requisitos: **JDK 21** e **Apache Maven 3.9+**.

```bash
mvn javafx:run
```

Para executar a suíte de testes unitários:

```bash
mvn test
```

> Na tela inicial, você pode clicar em **"Carregar Cenário Demo"** para preencher empresas, clientes (`CL-XXXX`), entregadores (`ENT-XXXX`) e encomendas de exemplo em Vitória da Conquista.

---

## Principais Funcionalidades

1. **Vínculo Multi-Loja por Código (`CL-XXXX` e `ENT-XXXX`):**
   - **Clientes:** aparecem exclusivamente nas lojas onde foram cadastrados ou adicionados pelo código `CL-XXXX`. Um mesmo cliente pode pertencer a várias lojas simultaneamente.
   - **Entregadores:** seguem a mesma lógica — trabalham somente para as lojas em que foram cadastrados/vinculados via código `ENT-XXXX`.
   - **Publicar no Rota Certa:** caso uma loja deseje abrir entregas confirmadas para entregadores externos (sem vínculo com aquela loja), ela publica no mural do **Rota Certa**; os entregadores recebem a rota e confirmam se desejam fazer ou recusar aquela entrega.
2. **Veículos, Consumo Individual e Paleta de 10 Cores:**
   - A velocidade média urbana (`km/h`) é fixa por tipo (`MOTO`: 35 km/h, `CARRO`: 28 km/h, `BICICLETA`: 15 km/h), enquanto o consumo (`km/L`) é configurado individualmente no cadastro de cada veículo.
   - Seleção entre **10 cores de rota** com prévia ao vivo do traçado e pino numerado.
3. **Mapa Viário Real de Vitória da Conquista (100% Offline):**
   - Malha real do **OpenStreetMap** embutida em `src/main/resources/com/rotacerta/data/vca_mapa.txt.gz` (**8.264 nós**, **12.851 segmentos viários com geometria curva**, **423 parques/praças**, **40 córregos** e **Lagoa das Bateias**), além de cerca de **85 a 90 pontos selecionáveis entre bairros, polos e vias com CEP** buscáveis ou selecionáveis clicando diretamente no mapa.
4. **Algoritmos de Roteirização:**
   - **A*** (`AlgoritmoAStar`), **TSP** (`OtimizadorRota`: matriz A* + Vizinho Mais Próximo + **2-Opt**) e **CVRP** (`RoteirizadorMultiEntregador`: **Sweep Algorithm**).

---

## Persistência Offline

Dados gravados automaticamente em CSV na pasta local `dados_rotacerta/`:
- `empresas.csv`
- `clientes.csv`
- `entregadores.csv`
- `encomendas.csv`
