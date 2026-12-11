# Projeto Impre (Servidor de Relatórios e Impressão - Lojas BB)

Aplicação Web Java (Servlets) desenvolvida para geração e emissão de relatórios, recibos e etiquetas em formato **PDF** via **JasperReports**, integrada com banco de dados **Firebird**.

---

## 📌 Sumário
- [Visão Geral](#-visão-geral)
- [Pilha Tecnológica (Tech Stack)](#-pilha-tecnológica-tech-stack)
- [Estrutura do Projeto](#-estrutura-do-projeto)
- [Banco de Dados](#-banco-de-dados)
- [Endpoints / Servlets e Parâmetros](#-endpoints--servlets-e-parâmetros)
- [Como Compilar e Executar (Build & Deploy)](#-como-compilar-e-executar-build--deploy)
- [Relatórios JasperReports](#-relatórios-jasperreports)
- [Dicas de Manutenção e Cuidados](#-dicas-de-manutenção-e-cuidados)

---

## 📖 Visão Geral

O **Impre** atua como um backend de impressão e geração de documentos para os sistemas de gestão das Lojas BB. 

Quando um operador realiza uma venda, compra, devolução, transferência ou consulta no sistema frente de caixa/ERP, o sistema chama uma URL HTTP deste servidor (ex: `http://localhost:8080/Impre/ReciboVD?codig=123`), o servlet processa os parâmetros, consulta o banco Firebird, preenche o relatório JasperReports e devolve o fluxo binário em PDF (`application/pdf`) direto para o navegador ou impressão.

---

## 🛠 Pilha Tecnológica (Tech Stack)

| Componente | Versão / Descrição | Observação |
|---|---|---|
| **Linguagem** | Java 7 (JDK `1.7.0_80`) | Necessário compilar com `-source 1.7 -target 1.7` |
| **Charset de Origem** | `ISO-8859-1` (Latin1) | Código-fonte e comentários utilizam acentuação Latin1 |
| **Servidor Web** | Apache Tomcat 7 | Especificação Servlet 2.5 (`web.xml`) |
| **Motor de Relatórios** | JasperReports 4.0.0 / 4.0.2 + iText 2.1.7 | Geração de PDFs em tempo real |
| **Código de Barras** | Barbecue 1.5-beta1 e Barcode4J 2.0 | Geração de códigos de barras para etiquetas |
| **Banco de Dados** | Firebird 2.5 via Jaybird (`2.1.6`) | Driver: `org.firebirdsql.jdbc.FBDriver` |
| **Diretório do Tomcat** | `C:\Tomcat7` | Pasta de deploy: `C:\Tomcat7\webapps` |

---

## 📂 Estrutura do Projeto

```text
d:\lojasbb\Impre/
├── .vscode/
│   └── tasks.json             # Tarefa de build no editor (Ctrl+Shift+B)
├── build.bat                  # Atalho em lote para executar build.ps1 com 2 cliques
├── build.ps1                  # Script principal de compilação, empacotamento e deploy
├── jasper/                    # Fontes .jrxml migrados do JasperServer (organizados por módulo)
│   ├── auditoria/
│   ├── caixafx/
│   ├── cheque/
│   ├── cliente/
│   ├── compras/
│   ├── contaspagar/
│   ├── contasreceber/
│   ├── devolucao/
│   ├── estoque/
│   ├── etiqueta/
│   ├── movimentacao/
│   ├── plconta/
│   └── vendas/
├── compilar_jasper.bat        # Recompila todos os .jrxml de jasper/ gerando os .jasper em WebContent/jasper
├── compilar_jasper.ps1        # Script PowerShell de extração e compilação dos relatórios
├── build.bat                  # Atalho em lote para executar build.ps1 com 2 cliques
├── build.ps1                  # Script principal de compilação, empacotamento e deploy
├── build/
│   └── classes/               # Classes compiladas (mantidas para compatibilidade Eclipse)
├── src/                       # Códigos-fonte Java (.java) e recursos adicionais (.jasper)
│   ├── compras/               # Servlets de relatório de compras (Compra, Compra2)
│   ├── Devolucoes/            # Servlets de devolução e troca (Dev, Dev2)
│   ├── etiqueta/              # Servlets de geração de etiquetas (GeraEtiqueta, Mod2)
│   ├── inventario/            # Servlets de inventário e contagem (inventario, histinven)
│   ├── movimentacao/          # Servlets de transferência entre lojas (recibomov)
│   ├── produtos/              # Servlets de histórico e promoções (HistProd, Promoativo)
│   ├── util/                  # Classes utilitárias (JasperServlet, Conexao, MigradorJasper, etc.)
│   ├── vendas/                # Servlets de vendas, recibos e resumos (ReciboVD, ReciboGAR, etc.)
│   └── lib/                   # JARs auxiliares em compilação (servlet-api, fonts, jasper)
├── WebContent/                # Raiz da aplicação Web (estrutura padrão do Tomcat)
│   ├── META-INF/              # MANIFEST.MF
│   ├── jasper/                # Modelos .jasper compilados dos 58 relatórios do JasperServer
│   ├── relatorios/            # Modelos de relatórios legados (.jasper)
│   └── WEB-INF/
│       ├── lib/               # 39 bibliotecas JAR utilizadas em runtime
│       ├── web.xml            # Mapeamento oficial dos Servlets e URLs
│       └── classes/           # Destino das classes compiladas (.class) em execução
└── iReport/                   # Arquivos fontes originais do Jasper (.jrxml)
```

---

## 🚀 Rotas do JasperServer Migradas (Totalmente Transparentes)

O `JasperServlet` atende em dois formatos para máxima flexibilidade:

### 1. Formato 100% Compatível com JasperServer (Transparente)
Se o seu sistema legado chamava o JasperServer pelo parâmetro `reportUnit`, basta mudar o host/porta/contexto para o `Impre`:
```text
http://localhost:8080/Impre/flow.html?reportUnit=/lojasbb/<modulo>/<relatorio>&param1=valor
```
*Exemplo:*
`http://localhost:8080/Impre/flow.html?reportUnit=/lojasbb/vendas/recibovd&Codig=1`

### 2. Formato Moderno / Direto
```text
http://localhost:8080/Impre/jasper/<modulo>/<relatorio>?param1=valor
```
*Exemplos:*
- Recibo de Venda: `http://localhost:8080/Impre/jasper/vendas/recibovd?Codig=1`
- Fechamento de Caixa: `http://localhost:8080/Impre/jasper/caixafx/fechamentocx?data1=01/09/2026&data2=04/09/2026`
- Compra por Fornecedor: `http://localhost:8080/Impre/jasper/compras/CompraFornecedor`

O servlet detecta o tipo de cada parâmetro (Data `dd/MM/yyyy` ou `yyyy-MM-dd`, Inteiro, BigDecimal, String) e injeta a conexão Firebird e o `SUBREPORT_DIR` automaticamente.

---

## 🗄 Banco de Dados

- **SGBD:** Firebird 2.5
- **Driver JDBC:** `org.firebirdsql.jdbc.FBDriver` (`jaybird-full-2.1.6.jar`)
- **String de Conexão Padrão:**
  ```text
  jdbc:firebirdsql:localhost/3050:C://banco//BD.FDB?defaultResultSetHoldable=True
  ```
- **Usuário Padrão:** `sysdba`
- **Senha Padrão:** `masterkey`
- **Tabelas e Views conhecidas utilizadas:**
  - `cad_loja` (usado em `PegaLoja.java`)
  - Tabelas de vendas, compras, movimentações, produtos e inventários referenciadas diretamente dentro das queries SQL dos arquivos `.jasper`.

---

## 🌐 Endpoints / Servlets e Parâmetros

A aplicação responde no contexto `/Impre`. A porta padrão do Tomcat é `8080`.

| URL / Rota | Classe Java | Parâmetros GET | Relatório Jasper Utilizado | Descrição |
|---|---|---|---|---|
| `/Impre/ReciboVD` | `vendas.ReciboVD` | `codig` | `relatorios/vendas/Recibovd.jasper` | Recibo de Venda principal em PDF |
| `/Impre/ReciboVD_SU` | `vendas.ReciboVD_SU` | `codig` | `relatorios/vendas/Recibovd_su.jasper` | Recibo de Venda simplificado / alternativo |
| `/Impre/ReciboGAR` | `vendas.ReciboGAR` | `codig` | `relatorios/vendas/Recibogar_novo.jasper` | Recibo de Garantia Estendida / Assistência |
| `/Impre/Compra` | `compras.Compra` | `codig` | `relatorios/compras/Compra.jasper` | Relatório de pedido de Compra |
| `/Impre/Compra2` | `compras.Compra2` | `codig`, `lj`, `nl` | `relatorios/compras/Compra2.jasper` | Pedido de Compra filtrando loja e quantidade |
| `/Impre/Dev` | `Devolucoes.Dev` | `dt1`, `dt2`, `k1`, `nl` | `relatorios/Devolucoes/Troca1.jasper` | Relatório de Trocas/Devoluções Modelo 1 |
| `/Impre/Dev2` | `Devolucoes.Dev2` | `dt1`, `dt2`, `k1`, `nl` | `relatorios/Devolucoes/Troca2.jasper` | Relatório de Trocas/Devoluções Modelo 2 |
| `/Impre/GeraEtiqueta` | `etiqueta.GeraEtiqueta` | `codig` | `relatorios/etiquetas/etiqueta.jasper` | Geração de etiquetas de código de barras |
| `/Impre/GeraEtiquetaMod2`| `etiqueta.GeraEtiquetaMod2`| `codig` | `relatorios/etiquetas/etiquetaMod2.jasper`| Geração de etiquetas (Modelo 2) |
| `/Impre/inventario` | `inventario.inventario` | `codig`, `tp`, `nl`, `cfor`, `for` | `relatorios/inventario/inventario{tp}.jasper` | Relatório de contagem e estoque do inventário |
| `/Impre/histinven` | `inventario.histinven` | `dt1`, `dt2`, `k1`, `nl` | `relatorios/inventario/histinven.jasper` | Histórico consolidado de inventários |
| `/Impre/recibomov` | `movimentacao.recibomov`| `codig` | `relatorios/movimentacao/movimentacao.jasper`| Recibo de transferência/movimentação entre lojas |
| `/Impre/HistProd` | `produtos.HistProd` | `K`, `Prod` | `relatorios/produtos/historicoprod.jasper` | Histórico de movimentações de um produto |
| `/Impre/HistProd2` | `produtos.HistProd2` | - | `relatorios/produtos/historicoprod2.jasper` | Histórico de produtos modelo 2 |
| `/Impre/Promoativo` | `produtos.Promoativo` | - | `relatorios/produtos/promoativa.jasper` | Relatório de produtos em promoção ativa |
| `/Impre/RelaGeral` | `vendas.RelaGeral` | `dt1`, `dt2`, `k1`, `nl` | `relatorios/vendas/resumgeral.jasper` | Resumo geral de faturamento e vendas por período |
| `/Impre/Vendasporvl` | `vendas.Vendasporvl` | `dt1`, `dt2` | `relatorios/vendas/vendavalores.jasper` | Relatório analítico de vendas por valores |
| `/Impre/testando` | `testando` | - | *(Nenhum)* | Servlet vazio para teste simples de conectividade |

---

## 🚀 Como Compilar e Executar (Build & Deploy)

O projeto possui automação completa configurada para compilar via Java 7 e fazer deploy no Tomcat 7 (`C:\Tomcat7`).

### 1. Pelo Atalho no Editor (Recomendado)
Pressione **`Ctrl + Shift + B`** (ou menu **Terminal** → **Run Build Task...**).
A tarefa executará o script PowerShell com política de bypass e fará o deploy automático.

### 2. Pelo Arquivo Batch (`build.bat`)
Dê dois cliques no arquivo `build.bat` na raiz do projeto, ou execute pelo terminal:
```powershell
.\build.bat
```

### 3. Pelo PowerShell (`build.ps1`)
```powershell
powershell -ExecutionPolicy Bypass -File .\build.ps1
```
*Se quiser apenas compilar sem copiar para o Tomcat, passe o parâmetro `-NoDeploy`.*

### O que o processo de build realiza:
1. Garante que `WebContent/WEB-INF/classes` e `build/classes` existam.
2. Copia os recursos de `src/` (arquivos `.jasper` de sub-relatórios) para o diretório de classes.
3. Compila todos os arquivos `.java` com `javac -encoding ISO-8859-1 -source 1.7 -target 1.7`.
4. Compacta o pacote `Impre.war` (ignorando pastas CVS).
5. Copia `Impre.war` para `C:\Tomcat7\webapps\Impre.war` e sincroniza as classes em `C:\Tomcat7\webapps\Impre\WEB-INF\classes` para hot-reload imediato sem reiniciar o Tomcat.

---

## 📊 Relatórios JasperReports

- **Formatos:**
  - `.jrxml`: Arquivo XML fonte onde o layout, query SQL e bandas do relatório são desenhados (editável pelo iReport).
  - `.jasper`: Arquivo compilado em binário pelo JasperReports, que o Servlet carrega em tempo de execução através do `JRLoader.loadObject(...)`.
- **Sub-relatórios:**
  - Diversos relatórios de vendas (ex: `Recibovd.jasper`) utilizam sub-relatórios como `Recibovd_subreport1.jasper`. O código passa o parâmetro `SUBREPORT_DIR = "vendas/"` para localização relativa correta.
- **Ferramenta de Edição recomendada:** **Jaspersoft iReport 4.0.0 a 4.0.2** (para garantir que o bytecode compilado do `.jasper` seja 100% compatível com a biblioteca `jasperreports-4.0.2.jar` em uso).

---

## ⚠️ Dicas de Manutenção e Cuidados

1. **Codificação dos Arquivos (`ISO-8859-1`):**
   - Ao editar arquivos `.java`, preserve a codificação Latin1 / ISO-8859-1 para evitar problemas com caracteres acentuados nos comentários e strings literais.
2. **Conexões com o Banco Firebird:**
   - A maioria dos servlets obtém conexão direta via `DriverManager.getConnection(...)`. Sempre garanta que a conexão seja fechada no bloco `finally` ou após o término do preenchimento do relatório para não esgotar as conexões do Firebird.
3. **Tomcat em Execução:**
   - O Tomcat 7 possui `autoDeploy="true"`. Sempre que o arquivo `Impre.war` ou as classes em `WEB-INF/classes` forem substituídos pelo build, o Tomcat recarrega o contexto de forma automática.
