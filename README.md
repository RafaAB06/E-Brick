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

- **Senhas** gravadas com bcrypt pela extensão `pgcrypto`; o login é conferido pela função `fn_autenticar_usuario`.
- **Regras no banco:** `sp_receber_compra`, `sp_finalizar_venda`, `sp_cancelar_venda` e `sp_cadastrar_cliente`, além de `CHECK`, `UNIQUE` e chaves estrangeiras.
- **Índices** nas chaves estrangeiras e nas buscas mais usadas (detalhes no [Dicionário de Dados](Documenta%C3%A7%C3%A3o/Dicion%C3%A1rio%20de%20Dados.md#índices)).
- **Grupos de acesso** no PostgreSQL (`grp_admin`, `grp_gerente`, `grp_vendedor`, `grp_estoque`, `grp_atendente`, `grp_backup`). O script cria também os usuários `usr_*` com a senha `pepinos`: troque-a fora do ambiente de aula.

---

## Tecnologias utilizadas

| Tecnologia | Finalidade |
|------------|------------|
| Eclipse | IDE para Java |
| VS Code | Frontend básico |
| Java 21 | Servidor HTTP próprio baseado no `com.sun.net.httpserver` |
| HTML5, CSS3 e JS | Frontend, sem frameworks |
| PostgreSQL 18 | Sistema Gerenciador de Banco de Dados (SGBD) |
| PostgreSQL JDBC 42.7 e org.json | Bibliotecas Java (na pasta `E-Brick/lib`) |
| Visual Paradigm Online | Modelagem UML |
| Git / GitHub | Versionamento e entrega do projeto |

---

## Estrutura do repositório

```text
📦 ebrick
├── 📁 Documentação
│
├── 📁 ebrick                     Projeto Java
│   ├── 📁 lib                    Driver do PostgreSQL e org.json
│   ├── 📁 web                    Telas (uma pasta por aba) + lib.js e lib.css
│   ├── 📁 docs                   Javadocs
│   ├── 📄 executar.bat           Compila e inicia
│
└── 📁 Sql
    ├── 📄 ebrick.sql             Criação completa do banco
    └── 📄 relatorios.sql         Relatórios
```

---

## Como executar

1. Criar um banco vazio chamado **`ebrick`** (ou rode `CREATE DATABASE ebrick;`);
2. Executar `Sql/ebrick.sql`;
3. Quando aparecer `&Brick em execução`, abra **<http://localhost:7777>** no navegador.

Entrar

| Usuário | Senha | Acesso |
|---|---|---|
| `admin` | `admin123` | Todas as abas |
| `vendedor` | `vendedor123` | Vendas, Clientes e consulta do Estoque |

Os dados iniciais trazem produtos com estoque zero. Para vender, primeiro registre uma compra e confirme o recebimento na aba **Compras**.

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
