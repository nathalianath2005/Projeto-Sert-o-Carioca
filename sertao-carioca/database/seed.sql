-- =====================================================================
--  SERTÃO CARIOCA · Dados iniciais (cardápio e textos do restaurante)
--  Executado pelo sistema uma única vez, quando as tabelas estão vazias.
--  Também pode ser rodado no HeidiSQL depois do schema.mysql.sql.
--  Preços e ingredientes são exemplos: edite pelo Painel da equipe.
-- =====================================================================

INSERT INTO categorias (nome, ordem) VALUES
  ('Pratos', 1),
  ('Sobremesas', 2),
  ('Bebidas', 3);

INSERT INTO pratos (categoria_id, nome, descricao, preco_centavos, cor, destaque) VALUES
  ((SELECT id FROM categorias WHERE nome = 'Pratos'),     'Carne de sol com macaxeira',  'Carne de sol na manteiga de garrafa, macaxeira cozida e vinagrete.', 5890, '#C98A5B', 1),
  ((SELECT id FROM categorias WHERE nome = 'Pratos'),     'Baião de dois',               'Arroz e feijão-de-corda com queijo coalho e coentro.',               4290, '#D9A441', 1),
  ((SELECT id FROM categorias WHERE nome = 'Pratos'),     'Escondidinho de carne seca',  'Purê de macaxeira gratinado com carne seca desfiada.',               4690, '#B5693F', 1),
  ((SELECT id FROM categorias WHERE nome = 'Pratos'),     'Feijão tropeiro',             'Feijão, farinha, bacon, linguiça e couve.',                          3890, '#8E9A4B', 0),
  ((SELECT id FROM categorias WHERE nome = 'Pratos'),     'Moqueca baiana',              'Peixe no leite de coco, dendê e pimentões.',                         6490, '#D9774A', 0),
  ((SELECT id FROM categorias WHERE nome = 'Sobremesas'), 'Cocada cremosa',              'Coco fresco e leite condensado, feita na hora.',                     1490, '#C9A06A', 0),
  ((SELECT id FROM categorias WHERE nome = 'Bebidas'),    'Suco de cajá',                'Polpa de cajá batida com gelo.',                                     1290, '#E0B04F', 0),
  ((SELECT id FROM categorias WHERE nome = 'Bebidas'),    'Caldo de cana',               'Caldo de cana gelado, com limão opcional.',                          1090, '#9AA55F', 0);

INSERT IGNORE INTO ingredientes (nome) VALUES
  ('Carne de sol'), ('Macaxeira'), ('Manteiga de garrafa'), ('Cebola roxa'), ('Tomate'), ('Coentro'),
  ('Arroz'), ('Feijão-de-corda'), ('Queijo coalho'), ('Carne seca'), ('Feijão'), ('Farinha de mandioca'),
  ('Bacon'), ('Linguiça'), ('Couve'), ('Peixe'), ('Leite de coco'), ('Azeite de dendê'), ('Pimentão'),
  ('Coco fresco'), ('Leite condensado'), ('Polpa de cajá'), ('Gelo'), ('Cana-de-açúcar'), ('Limão');

INSERT INTO prato_ingredientes (prato_id, ingrediente_id)
  SELECT p.id, i.id FROM pratos p JOIN ingredientes i ON
    (p.nome = 'Carne de sol com macaxeira' AND i.nome IN ('Carne de sol','Macaxeira','Manteiga de garrafa','Cebola roxa','Tomate','Coentro'))
 OR (p.nome = 'Baião de dois'              AND i.nome IN ('Arroz','Feijão-de-corda','Queijo coalho','Coentro','Manteiga de garrafa'))
 OR (p.nome = 'Escondidinho de carne seca' AND i.nome IN ('Macaxeira','Carne seca','Queijo coalho','Manteiga de garrafa'))
 OR (p.nome = 'Feijão tropeiro'            AND i.nome IN ('Feijão','Farinha de mandioca','Bacon','Linguiça','Couve'))
 OR (p.nome = 'Moqueca baiana'             AND i.nome IN ('Peixe','Leite de coco','Azeite de dendê','Pimentão','Tomate','Coentro'))
 OR (p.nome = 'Cocada cremosa'             AND i.nome IN ('Coco fresco','Leite condensado'))
 OR (p.nome = 'Suco de cajá'               AND i.nome IN ('Polpa de cajá','Gelo'))
 OR (p.nome = 'Caldo de cana'              AND i.nome IN ('Cana-de-açúcar','Gelo','Limão'));

INSERT INTO configuracoes (chave, valor) VALUES
  ('nome',            'Sertão Carioca'),
  ('slogan',          'O sabor do Nordeste no coração do Rio'),
  ('historia_titulo1','Como tudo começou'),
  ('historia_texto1', 'O Sertão Carioca nasceu da vontade de levar o sabor da cozinha nordestina para a Feira de São Cristóvão. Das receitas de família ao tempero feito na hora, cada prato conta um pouco do sertão que mora na memória de quem cozinha.'),
  ('historia_titulo2','Sabores do Nordeste'),
  ('historia_texto2', 'Carne de sol, macaxeira, queijo coalho, feijão-de-corda e muito coentro: ingredientes simples, preparados com calma, para quem quer sentir o Nordeste em cada garfada.'),
  ('historia_titulo3','Na Feira de São Cristóvão'),
  ('historia_texto3', 'A feira é um dos principais pontos de encontro da cultura nordestina no Rio de Janeiro. É aqui que o Sertão Carioca recebe moradores e turistas, com música, conversa e boa mesa.'),
  ('endereco_nome',   'Feira de São Cristóvão'),
  ('endereco_linha',  'Pavilhão de São Cristóvão · Campo de São Cristóvão · Rio de Janeiro – RJ'),
  ('referencia',      'Dentro da feira, na área de alimentação'),
  ('horario',         'Terça a domingo · 11h às 22h'),
  ('telefone',        '(21) 90000-0000'),
  ('mapa_busca',      'Feira de São Cristóvão, Rio de Janeiro');
