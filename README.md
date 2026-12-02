# &Brick — Gerenciador de depósito e loja de materiais de construção

> Trabalho Final A1 — Ciência da Computação | UNOESC São Miguel do Oeste — 2026/02 <br/>
> <br/>
> Disciplinas: Engenharia de Software I | Banco de Dados II | Programação II <br/>
> Professores: Franciele Petry | Otilia Donato Barbosa | Roberson Junior Fernandes Alves <br/>

---

## Resumo

O &Brick é um sistema fictício de gerenciamento desenvolvido para uma loja de materiais de construção, com o objetivo de centralizar e otimizar processos administrativos e comerciais. O projeto busca ajudar no controle de compras, estoque e vendas, permitindo acompanhar tudo, desde a aquisição até a venda ao cliente.

O sistema busca proporcionar maior organização, reduzir inconsistências nas informações e facilitar o gerenciamento das operações, oferecendo uma estrutura integrada para melhorar a eficiência e apoiar a tomada de decisões do estabelecimento.

---

## Funcionalidades

Cada usuário vê apenas as abas liberadas pelas suas permissões. O servidor confere a permissão de novo em cada ação.

| Aba | O que faz | Permissões |
|---|---|---|
| Início | Painel com produtos para repor, vendas a receber e compras aguardando recebimento | Qualquer usuário |
| Estoque | Produtos e categorias, com estoque calculado e filtro "Para repor" (estoque no mínimo ou abaixo) | `CONSULTAR_ESTOQUE`, `CADASTRAR_PRODUTO`, `EDITAR_PRODUTO`, `EXCLUIR_PRODUTO` |
| Compras | Pedidos aos fornecedores: registrar, editar enquanto em aberto, confirmar o recebimento (a mercadoria entra no estoque) e cancelar | `REALIZAR_COMPRA` |
| Vendas | Vendas com ou sem cliente identificado, desconto, pagamento em uma ou mais formas e cancelamento (os produtos voltam ao estoque) | `REALIZAR_VENDA` |
| Clientes | Pessoas físicas (CPF) e jurídicas (CNPJ) | `CADASTRAR_CLIENTE`, `EDITAR_CLIENTE` |
| Fornecedores | Empresas de quem a loja compra | `CADASTRAR_FORNECEDOR`, `EDITAR_FORNECEDOR` |
| Usuários | Logins, senhas e permissões de cada pessoa | `GERENCIAR_USUARIOS`, `GERENCIAR_PERMISSOES` |

### Ciclo do estoque

O estoque não é digitado: ele é calculado pela view `vw_estoque` a partir das movimentações.

```text
Compra ABERTA ──(confirmar recebimento)──► RECEBIDA ......... entra no estoque
       └──────────────(cancelar)─────────► CANCELADA ........ não conta

Venda  ABERTA ──(pagamentos cobrem o total)──► FINALIZADA ... sai do estoque
  (já reserva)  └──────────(cancelar)────────► CANCELADA .... volta ao estoque
```

---

## Requisitos Funcionais

| ID | Descrição |
|---|---|
| RF01 | O sistema deve permitir o cadastro, a consulta, a edição e a exclusão de produtos, armazenando informações como código, nome, descrição, categoria, unidade de medida, preço de venda e estoque mínimo. |
| RF02 | O sistema deve permitir o cadastro, a consulta, a edição e a exclusão de categorias de produtos. |
| RF03 | O sistema deve permitir o cadastro, a consulta, a edição e a exclusão de fornecedores, armazenando informações como nome, CNPJ, endereço, telefone e e-mail. |
| RF04 | O sistema deve permitir o cadastro, a consulta, a edição e a exclusão de clientes, contemplando pessoas físicas e jurídicas, com seus respectivos dados cadastrais e informações de contato. |
| RF05 | O sistema deve permitir o cadastro e o gerenciamento de usuários, vinculando-os aos funcionários e às respectivas permissões de acesso. |
| RF06 | O sistema deve permitir o gerenciamento de permissões, definindo quais funcionalidades cada usuário pode acessar. |
| RF07 | O sistema deve permitir o registro e o gerenciamento de compras realizadas junto aos fornecedores, incluindo os produtos, as quantidades e os valores envolvidos. |
| RF08 | O sistema deve permitir a consulta ao histórico de compras, apresentando informações sobre fornecedores, produtos, quantidades, valores e datas. |
| RF09 | O sistema deve atualizar automaticamente o estoque dos produtos após a confirmação de uma compra. |
| RF10 | O sistema deve permitir o registro e o gerenciamento de vendas realizadas para clientes, incluindo os produtos, as quantidades e os valores envolvidos. |
| RF11 | O sistema deve atualizar automaticamente o estoque dos produtos após a confirmação de uma venda. |
| RF12 | O sistema deve permitir o cancelamento de compras e vendas, realizando os ajustes necessários no estoque. |
| RF13 | O sistema deve permitir a consulta e o acompanhamento das quantidades disponíveis em estoque. |
| RF14 | O sistema deve permitir a identificação de produtos cujo estoque esteja igual ou abaixo da quantidade mínima estabelecida. |

---

## Requisitos Não Funcionais

| ID | Descrição |
|---|---|
| RNF01 | O sistema deve ser desenvolvido utilizando a linguagem de programação Java |
| RNF02 | O sistema deve utilizar o PostgreSQL 18 como sistema gerenciador de banco de dados. |
| RNF03 | O sistema deve possuir uma interface intuitiva e organizada, facilitando a utilização de suas funcionalidades. |
| RNF04 | O sistema deve adaptar sua interface a diferentes resoluções de tela, mantendo a legibilidade e a organização dos elementos. |
| RNF05 | O sistema deve garantir a integridade e a consistência dos dados armazenados, utilizando mecanismos de validação e restrições no banco de dados. |
| RNF06 | O sistema deve utilizar mecanismos de autenticação e controle de acesso para impedir que usuários não autorizados acessem funcionalidades restritas. |
| RNF07 | O sistema deve utilizar operações transacionais para garantir a consistência das operações que envolvam múltiplas alterações no banco de dados. |
| RNF08 | O sistema deve ser compatível com versões modernas dos navegadores Google Chrome, Mozilla Firefox e Microsoft Edge. |
| RNF09 | O código-fonte deve ser organizado em módulos e classes com responsabilidades definidas, facilitando a manutenção e a evolução do sistema. |

---

## Diagrama Entidade-Relacionamento

![Diagrama Entidade-Relacionamento do &Brick](Documenta%C3%A7%C3%A3o/Diagrama%20ER/Diagrama_Ebrick.png)

[Abrir o diagrama em PDF](Documenta%C3%A7%C3%A3o/Diagrama%20ER/Diagrama_Ebrick.pdf) · [Dicionário de Dados](Documenta%C3%A7%C3%A3o/Dicion%C3%A1rio%20de%20Dados.md)

## Banco de dados

| Arquivo | Conteúdo |
|---|---|
| [`Sql/ebrick.sql`](Sql/ebrick.sql) | Script completo: 15 tabelas, índices, funções, procedures, views, dados iniciais e grupos de acesso |
| [`Sql/relatorios.sql`](Sql/relatorios.sql) | Consultas dos relatórios (vendas por período, mais vendidos, contas a receber, estoque abaixo do mínimo...) |

- **Senhas** gravadas com bcrypt pela extensão `pgcrypto`; o login é conferido pela função `fn_autenticar_usuario`.
- **Regras no banco:** `sp_receber_compra`, `sp_finalizar_venda`, `sp_cancelar_venda` e `sp_cadastrar_cliente`, além de `CHECK`, `UNIQUE` e chaves estrangeiras.
- **Índices** nas chaves estrangeiras e nas buscas mais usadas (detalhes no [Dicionário de Dados](Documenta%C3%A7%C3%A3o/Dicion%C3%A1rio%20de%20Dados.md#índices)).
- **Grupos de acesso** no PostgreSQL (`grp_admin`, `grp_gerente`, `grp_vendedor`, `grp_estoque`, `grp_atendente`, `grp_backup`). O script cria também os usuários `usr_*` com a senha `pepinos`: troque-a fora do ambiente de aula.

---

## Tecnologias utilizadas

| Tecnologia | Finalidade |
|------------|------------|
| Java 21 (compatível com 17 ou superior) | Backend: servidor HTTP próprio (`com.sun.net.httpserver`) |
| HTML5, CSS3 e JavaScript (módulos ES) | Frontend, sem frameworks |
| PostgreSQL 18 (compatível com 16 ou superior) | Sistema Gerenciador de Banco de Dados (SGBD) |
| PostgreSQL JDBC 42.7 e org.json | Bibliotecas Java (na pasta `E-Brick/lib`) |
| Visual Paradigm Online | Modelagem UML |
| Git / GitHub | Versionamento e entrega do projeto |

---

## Estrutura do repositório

```text
📦 ebrick
├── 📁 Documentação
│   ├── 📁 Caso de Uso            Módulos de compras, estoque e vendas
│   ├── 📁 Diagrama de Classes
│   ├── 📁 Diagrama ER            Diagrama entidade-relacionamento (PDF e PNG)
│   ├── 📁 Sequência              Adição de produto, compra e venda
│   └── 📄 Dicionário de Dados.md
│
├── 📁 E-Brick                    Projeto Java (Eclipse)
│   ├── 📁 lib                    Driver do PostgreSQL e org.json
│   ├── 📁 src/br/edu/unoesc/ebrick
│   │   ├── auth                  Login, sessões, abas e permissões
│   │   ├── config                Leitura do ebrick.properties
│   │   ├── entities              Entidades, fábricas e repositórios (SQL)
│   │   ├── http                  Servidor, handlers de cada aba e utilitários
│   │   ├── main                  Classe Main
│   │   ├── sql                   Pool de conexões, transações e tradução de erros
│   │   └── validator             Validação de CPF, CNPJ, telefone, e-mail...
│   ├── 📁 web                    Telas (uma pasta por aba) + lib.js e lib.css
│   ├── 📄 ebrick.properties.exemplo
│   ├── 📄 executar.bat           Compila e inicia no Windows
│   └── 📄 executar.sh            Compila e inicia no Linux/macOS
│
└── 📁 Sql
    ├── 📄 ebrick.sql             Criação completa do banco
    └── 📄 relatorios.sql         Consultas dos relatórios
```

---

## Como executar

### 1. Pré-requisitos

- **Java JDK 17 ou superior** (o projeto usa o 21).
- **PostgreSQL 16 ou superior** (o projeto usa o 18), com o pgAdmin ou o `psql`.

### 2. Criar o banco

1. No pgAdmin, crie um banco vazio chamado **`ebrick`** (ou rode `CREATE DATABASE ebrick;`).
2. Abra o **Query Tool** nesse banco, carregue o arquivo [`Sql/ebrick.sql`](Sql/ebrick.sql) e execute o script inteiro.
   Pelo terminal: `psql -U postgres -d ebrick -f Sql/ebrick.sql`

Para começar do zero, apague o banco, crie-o de novo e rode o script outra vez.

### 3. Configurar a conexão (se precisar)

O sistema se conecta em `localhost:5432`, banco `ebrick`, usuário `postgres`, senha `postgres`. Se a senha do seu PostgreSQL for outra, copie `E-Brick/ebrick.properties.exemplo` para `E-Brick/ebrick.properties` e ajuste. Esse arquivo não vai para o Git.

### 4. Iniciar o sistema

**Pelo Eclipse:** *File → Import → Existing Projects into Workspace*, escolha a pasta `E-Brick` e execute `br.edu.unoesc.ebrick.main.Main` como *Java Application*.

**Sem IDE:** dê dois cliques em `E-Brick/executar.bat` (Windows) ou rode `./E-Brick/executar.sh` (Linux/macOS).

Quando aparecer `&Brick em execução`, abra **<http://localhost:7777>** no navegador.

### 5. Entrar

| Usuário | Senha | Acesso |
|---|---|---|
| `admin` | `admin123` | Todas as abas |
| `vendedor` | `vendedor123` | Vendas, Clientes e consulta do Estoque |

Os dados iniciais trazem produtos com estoque zero. Para vender, primeiro registre uma compra e confirme o recebimento na aba **Compras**.

### Problemas comuns

| Mensagem ou sintoma | O que fazer |
|---|---|
| `Falha ao conectar ao banco de dados` | Confira se o PostgreSQL está rodando, se o banco `ebrick` foi criado com o script e a senha em `ebrick.properties` |
| `Falha ao iniciar o servidor na porta 7777` | Outro programa usa a porta: mude `servidor.porta` no `ebrick.properties` |
| Eclipse: *Unbound classpath container JavaSE-17* | *Project → Properties → Java Build Path → Libraries*: escolha o JDK instalado |
| Tela antiga depois de atualizar o código | Recarregue a página com `Ctrl + F5` |

---

## Documentação

| Documento | Arquivos |
|---|---|
| Diagrama Entidade-Relacionamento | [PDF](Documenta%C3%A7%C3%A3o/Diagrama%20ER/Diagrama_Ebrick.pdf) · [PNG](Documenta%C3%A7%C3%A3o/Diagrama%20ER/Diagrama_Ebrick.png) |
| Dicionário de Dados | [Dicionário de Dados.md](Documenta%C3%A7%C3%A3o/Dicion%C3%A1rio%20de%20Dados.md) |
| Diagrama de Classes | [Diagrama de Classes.png](Documenta%C3%A7%C3%A3o/Diagrama%20de%20Classes/Diagrama%20de%20Classes.png) |
| Casos de Uso | [Compras](Documenta%C3%A7%C3%A3o/Caso%20de%20Uso/Modulo%20de%20Compras.png) · [Estoque](Documenta%C3%A7%C3%A3o/Caso%20de%20Uso/Modulo%20de%20Estoque.png) · [Vendas](Documenta%C3%A7%C3%A3o/Caso%20de%20Uso/Modulo%20de%20Vendas.png) |
| Diagramas de Sequência | [Adição de produto](Documenta%C3%A7%C3%A3o/Sequ%C3%AAncia/Sequ%C3%AAncia%20Adi%C3%A7%C3%A3o%20Produto.png) · [Compra](Documenta%C3%A7%C3%A3o/Sequ%C3%AAncia/Sequ%C3%AAncia%20Compra.png) · [Venda](Documenta%C3%A7%C3%A3o/Sequ%C3%AAncia/Sequ%C3%AAncia%20Venda.png) |

---

## Devs

<table>
  <tr>
    <td align="center">
      <img width="150" height="150" alt="Arthur Rosanelli" src="https://github.com/user-attachments/assets/2086a702-533b-42a1-a3c3-7efef403f3a6"><br/>
      <strong>Arthur Rosanelli</strong><br/>
      Matrícula: 449641
    </td>
    <td align="center">
      <img width="150" height="150" alt="Daniel Christani" src="https://github.com/user-attachments/assets/fcd45e00-321e-4e50-a443-3dc22c970629"><br/>
      <strong>Daniel Christani</strong><br/>
      Matrícula: 449472
    </td>
    <td align="center">
      <img width="150" height="150" alt="Eduardo Ari Rebonatto Muller" src="https://github.com/user-attachments/assets/e42998d1-a40e-472c-8617-98fa9f35791a"><br/>
      <strong>Eduardo Ari Rebonatto Muller</strong><br/>
      Matrícula: 447913
    </td>
    <td align="center">
      <img width="150" height="150" alt="Rafael Brustolin" src="https://github.com/user-attachments/assets/897ab409-2def-4d9c-9c35-c0d8281d95b1"><br/>
      <strong>Rafael Brustolin</strong><br/>
      Matrícula: 431507
    </td>
  </tr>
</table>
