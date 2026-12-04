-- =====================================================================
--  SERTÃO CARIOCA · Estrutura do banco de dados (MySQL / MariaDB)
--  Pode ser executado no HeidiSQL (Arquivo > Carregar arquivo SQL > F9)
--  ou automaticamente pelo sistema ao iniciar. É seguro rodar mais de uma
--  vez: só cria o que ainda não existe.
--  Valores em dinheiro são guardados em CENTAVOS (ex.: R$ 58,90 = 5890).
-- =====================================================================

-- Categorias do cardápio (Pratos, Sobremesas, Bebidas)
CREATE TABLE IF NOT EXISTS categorias (
  id    INT UNSIGNED NOT NULL AUTO_INCREMENT,
  nome  VARCHAR(60)  NOT NULL,
  ordem INT          NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uq_categorias_nome (nome)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Pratos do cardápio
CREATE TABLE IF NOT EXISTS pratos (
  id             INT UNSIGNED NOT NULL AUTO_INCREMENT,
  categoria_id   INT UNSIGNED NOT NULL,
  nome           VARCHAR(80)  NOT NULL,
  descricao      VARCHAR(300) NOT NULL DEFAULT '',
  preco_centavos INT UNSIGNED NOT NULL,
  imagem_url     VARCHAR(300) NULL,                 -- foto do prato (opcional)
  cor            CHAR(7)      NOT NULL DEFAULT '#C98A5B', -- cor usada quando não há foto
  destaque       TINYINT(1)   NOT NULL DEFAULT 0,   -- 1 = prato de destaque da casa
  ativo          TINYINT(1)   NOT NULL DEFAULT 1,   -- 0 = escondido do cardápio
  criado_em      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_pratos_categoria (categoria_id),
  CONSTRAINT fk_sc_pratos_categoria FOREIGN KEY (categoria_id) REFERENCES categorias (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Ingredientes (cada nome aparece uma única vez)
CREATE TABLE IF NOT EXISTS ingredientes (
  id   INT UNSIGNED NOT NULL AUTO_INCREMENT,
  nome VARCHAR(60)  NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_ingredientes_nome (nome)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Liga pratos aos ingredientes (relação N:N)
CREATE TABLE IF NOT EXISTS prato_ingredientes (
  prato_id       INT UNSIGNED NOT NULL,
  ingrediente_id INT UNSIGNED NOT NULL,
  PRIMARY KEY (prato_id, ingrediente_id),
  KEY idx_pi_ingrediente (ingrediente_id),
  CONSTRAINT fk_sc_pi_prato       FOREIGN KEY (prato_id)       REFERENCES pratos (id) ON DELETE CASCADE,
  CONSTRAINT fk_sc_pi_ingrediente FOREIGN KEY (ingrediente_id) REFERENCES ingredientes (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Pedidos feitos pelos clientes
CREATE TABLE IF NOT EXISTS pedidos (
  id              INT UNSIGNED NOT NULL AUTO_INCREMENT,
  codigo          VARCHAR(10)  NOT NULL,            -- código mostrado ao cliente (ex.: SC-7K2M)
  cliente_token   VARCHAR(64)  NOT NULL,            -- identifica o aparelho do cliente (histórico)
  nome_cliente    VARCHAR(80)  NOT NULL,
  telefone        VARCHAR(20)  NULL,
  observacao      VARCHAR(300) NULL,
  forma_pagamento ENUM('Pix','Cartão','Dinheiro') NOT NULL,
  status          ENUM('recebido','em_preparo','pronto','entregue','cancelado') NOT NULL DEFAULT 'recebido',
  total_centavos  INT UNSIGNED NOT NULL,
  criado_em       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  atualizado_em   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_pedidos_codigo (codigo),
  KEY idx_pedidos_token (cliente_token),
  KEY idx_pedidos_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Itens de cada pedido (guarda nome e preço da hora da compra)
CREATE TABLE IF NOT EXISTS itens_pedido (
  id             INT UNSIGNED      NOT NULL AUTO_INCREMENT,
  pedido_id      INT UNSIGNED      NOT NULL,
  prato_id       INT UNSIGNED      NOT NULL,
  nome_prato     VARCHAR(80)       NOT NULL,
  preco_centavos INT UNSIGNED      NOT NULL,
  quantidade     SMALLINT UNSIGNED NOT NULL,
  observacao     VARCHAR(200)      NULL,
  PRIMARY KEY (id),
  KEY idx_itens_pedido (pedido_id),
  KEY idx_itens_prato (prato_id),
  CONSTRAINT fk_sc_itens_pedido FOREIGN KEY (pedido_id) REFERENCES pedidos (id) ON DELETE CASCADE,
  CONSTRAINT fk_sc_itens_prato  FOREIGN KEY (prato_id)  REFERENCES pratos (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Funcionários que acessam o Painel da equipe (senha guardada com hash)
CREATE TABLE IF NOT EXISTS usuarios (
  id         INT UNSIGNED NOT NULL AUTO_INCREMENT,
  usuario    VARCHAR(40)  NOT NULL,
  nome       VARCHAR(80)  NOT NULL,
  senha_hash VARCHAR(200) NOT NULL,
  salt       VARCHAR(64)  NOT NULL,
  papel      VARCHAR(20)  NOT NULL DEFAULT 'funcionario',
  criado_em  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_usuarios_usuario (usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Textos e informações do restaurante (história, endereço, horário...)
CREATE TABLE IF NOT EXISTS configuracoes (
  chave VARCHAR(40) NOT NULL,
  valor TEXT        NOT NULL,
  PRIMARY KEY (chave)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
