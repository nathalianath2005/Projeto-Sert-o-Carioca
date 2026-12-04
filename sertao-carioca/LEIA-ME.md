# Sertão Carioca: Spring Boot + React + MySQL

- **Backend:** Java 17 + Spring Boot 3 (pasta `backend/`). Mesmas rotas `/api/...` da versão anterior.
- **Frontend:** React (pasta `frontend/`). O visual e os endereços (`#/cardapio`, `#/equipe`…) não mudaram.
- **Banco:** MySQL da faculdade, `20262m.prjint4_nordestino`, porta **3306** (o mesmo do HeidiSQL).
  As tabelas e os dados da versão anterior continuam valendo, e a senha do `admin` também.

## 1. O que precisa ter instalado
- **Java 17 ou mais novo** (JDK). Baixe em https://adoptium.net (Windows, .msi; marque "Set JAVA_HOME").
  Para conferir, no terminal: `java -version`
- **Node.js**: só se for mexer nas telas.

## 2. Preencher usuário e senha do banco (uma vez só)
Abra **`config-banco.env`** (pasta principal, ao lado de `backend` e `frontend`) no Bloco de Notas
e preencha `DB_USER=` e `DB_PASSWORD=` com os dados do HeidiSQL.
Se você já tinha preenchido na versão anterior, é só copiar o arquivo antigo para cá.

## 3. Ligar o sistema
**Jeito mais fácil (Windows):** dois cliques em **`iniciar-sistema.cmd`**.
Na primeira vez ele baixa o Maven e as bibliotecas do Spring, o que leva alguns minutos e precisa de internet.

Quando aparecer **"Sertão Carioca no ar!"**, abra **http://localhost:8080**.
Painel da equipe: **http://localhost:8080/#/equipe**, usuário `admin`, senha inicial `sertao123`
(ou a que vocês já trocaram). Para desligar: `Ctrl + C` no terminal.

**Pelo IntelliJ IDEA:** File → Open → escolha a pasta **`backend`** → espere o Maven carregar →
abra `SertaoCariocaApplication.java` e clique no ▶ verde.

**Pelo VS Code:** instale o "Extension Pack for Java", abra a pasta do projeto, abra
`backend/src/main/java/br/senac/sertaocarioca/SertaoCariocaApplication.java` e clique em **Run**.

**Com Maven instalado:** `cd backend` e depois `mvn spring-boot:run`.

## 4. Mexeu nas telas (frontend)?
As telas prontas ficam em `backend/src/main/resources/static` (já vêm geradas). Depois de alterar algo em `frontend/src`:
```
cd frontend
npm.cmd install
npm.cmd run build
```
e ligue o backend de novo.

Para ver as mudanças na hora enquanto programa: deixe o backend ligado (porta 8080) e, em outro terminal,
`cd frontend` e `npm.cmd run dev`, e abra **http://localhost:5173**.

## 5. Testar fora da faculdade (MySQL no seu PC)
O servidor da faculdade normalmente só aceita conexão pela rede da faculdade/VPN. Em casa, instale o XAMPP,
ligue o MySQL e, no `config-banco.env`, use `DB_HOST=localhost`, `DB_USER=root` e `DB_PASSWORD=` (vazio).
O sistema cria o banco e as tabelas sozinho.

## 6. Se aparecer erro
| Mensagem | O que fazer |
|---|---|
| Falta instalar o Java | Instale o JDK 17+ (item 1) e abra o terminal de novo |
| Falta preencher o usuário do banco | Preencha `config-banco.env` |
| Usuário ou senha incorretos | Confira com o HeidiSQL |
| Servidor não respondeu / não encontrado | Use a rede da faculdade/VPN, ou o MySQL local (item 5) |
| Sem permissão para criar tabelas | No HeidiSQL, rode `database/schema.mysql.sql` e depois `database/seed.sql` (F9) |
| Tabela já existe com outra estrutura | Renomeie/apague essa tabela antiga no HeidiSQL |
| Port 8080 was already in use | O sistema já está aberto em outro terminal: feche-o. Ou use outra porta: `set PORT=8081` antes de ligar |
| Exige SSL | `DB_SSL=true` no `config-banco.env` |

## 7. Organização do código
```
config-banco.env                 dados do banco (porta 3306)
iniciar-sistema.cmd              liga o sistema no Windows
database/                        schema.mysql.sql e seed.sql (para rodar no HeidiSQL, se precisar)

backend/  (Spring Boot)
  pom.xml                                    dependências (web, jdbc, mysql)
  src/main/java/br/senac/sertaocarioca/
    SertaoCariocaApplication.java            início: testa o banco e liga o servidor
    config/ConfigBanco.java                  lê o config-banco.env e monta a conexão JDBC
    config/WebConfig.java                    login obrigatório no /api/admin, pasta de fotos, formato das datas
    banco/InicializadorBanco.java            cria tabelas, cardápio inicial e usuário admin
    banco/Db.java                            atalhos do JdbcTemplate
    banco/Senhas.java                        hash das senhas (scrypt, compatível com a versão anterior)
    seguranca/Sessoes.java, FiltroEquipe.java  login da equipe (token) e bloqueio após 5 erros
    api/ClienteController.java               rotas públicas: cardápio, pedidos, meus pedidos
    api/EquipeController.java                rotas do painel: login, pedidos, pratos, foto, restaurante
    api/BancoController.java                 aba "Banco de dados": tabelas, consulta SELECT, cópia .sql
    api/CardapioService.java, PedidoService.java   regras de negócio + transações (@Transactional)
    erro/                                    respostas de erro {"erro": "..."} em português
    util/Validacao.java                      conferência dos dados (texto, preço, ids)
  src/main/resources/application.properties  porta 8080, pool de conexões, fuso -03:00
  src/main/resources/static/                 telas React já compiladas
  uploads/                                   fotos dos pratos (no banco fica só o caminho)

frontend/  (React + Vite)
  src/App.jsx, src/paginas/..., src/componentes/..., src/lib/...
```

## 8. Rotas da API
| Método | Rota | Para quê |
|---|---|---|
| GET | /api/restaurante, /api/categorias, /api/pratos, /api/mais-pedidos, /api/pratos/{id} | Cardápio e textos |
| POST | /api/pedidos | Cliente faz o pedido |
| GET | /api/pedidos/{codigo}, /api/meus-pedidos?token= | Acompanhar e histórico |
| POST | /api/login, /api/logout, /api/admin/senha | Login da equipe |
| GET/PATCH | /api/admin/pedidos, /api/admin/pedidos/{id} | Ver pedidos e mudar status |
| GET/POST/PUT/PATCH/DELETE | /api/admin/pratos, /api/admin/pratos/{id} | Cardápio |
| POST | /api/admin/upload | Foto do prato |
| PUT | /api/admin/restaurante | Textos do restaurante |
| GET/POST | /api/admin/banco, /api/admin/banco/tabela/{nome}, /api/admin/banco/sql, /api/admin/banco/download | Aba Banco de dados |
