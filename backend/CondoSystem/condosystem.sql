-- =====================================================================
-- CondoSystem - Banco de dados MySQL 8+
-- Uso: mysql -u root -p < condosystem.sql
-- =====================================================================
DROP DATABASE IF EXISTS condosystem;
CREATE DATABASE condosystem CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE condosystem;

-- Unidade (apartamento/casa) -> classe Unidade
CREATE TABLE unidade (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    numero  VARCHAR(20) NOT NULL UNIQUE
) ENGINE=InnoDB;

-- Credenciais e perfil de acesso dos 3 tipos de cadastro
CREATE TABLE usuario (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    nome        VARCHAR(120) NOT NULL,
    cpf         CHAR(14)     NOT NULL UNIQUE,          -- formato 000.000.000-00
    email       VARCHAR(150) NOT NULL UNIQUE,          -- usado como login
    senha_hash  VARCHAR(100) NOT NULL,                 -- BCrypt
    perfil      ENUM('MORADOR','PORTEIRO','SINDICO') NOT NULL,
    ativo       TINYINT(1)   NOT NULL DEFAULT 1,       -- morador auto-cadastrado nasce inativo
    criado_em   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_usuario_perfil (perfil)
) ENGINE=InnoDB;

-- Dados específicos do morador -> classes Morador / MoradorInadimplente
-- taxa_pendente > 0  => morador inadimplente (não pode reservar)
CREATE TABLE morador (
    usuario_id     BIGINT NOT NULL PRIMARY KEY,
    unidade_id     BIGINT NOT NULL,
    taxa_pendente  DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    CONSTRAINT fk_morador_usuario FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE CASCADE,
    CONSTRAINT fk_morador_unidade FOREIGN KEY (unidade_id) REFERENCES unidade(id),
    CONSTRAINT ck_morador_taxa CHECK (taxa_pendente >= 0)
) ENGINE=InnoDB;

-- Área comum -> classe AreaComum
CREATE TABLE area_comum (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    nome        VARCHAR(100) NOT NULL UNIQUE,
    capacidade  INT          NOT NULL,
    descricao   VARCHAR(255) NULL,
    ativa       TINYINT(1)   NOT NULL DEFAULT 1,
    CONSTRAINT ck_area_capacidade CHECK (capacidade > 0)
) ENGINE=InnoDB;

-- Reserva -> classe Reserva (status = StatusReserva)
CREATE TABLE reserva (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    morador_id         BIGINT   NOT NULL,
    area_comum_id      BIGINT   NOT NULL,
    inicio             DATETIME NOT NULL,
    fim                DATETIME NOT NULL,
    numero_convidados  INT      NULL,
    status             ENUM('SOLICITADA','CONFIRMADA','CANCELADA') NOT NULL DEFAULT 'SOLICITADA',
    criado_em          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reserva_morador FOREIGN KEY (morador_id)    REFERENCES morador(usuario_id),
    CONSTRAINT fk_reserva_area    FOREIGN KEY (area_comum_id) REFERENCES area_comum(id),
    CONSTRAINT ck_reserva_periodo CHECK (fim > inicio),
    INDEX idx_reserva_area_periodo (area_comum_id, inicio, fim),
    INDEX idx_reserva_morador (morador_id)
) ENGINE=InnoDB;

-- Controle de portaria: entrada/saída de visitantes
CREATE TABLE registro_acesso (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    nome_visitante  VARCHAR(120) NOT NULL,
    documento       VARCHAR(30)  NULL,
    unidade_id      BIGINT       NOT NULL,
    reserva_id      BIGINT       NULL,        -- preenchido quando é convidado de uma reserva
    porteiro_id     BIGINT       NOT NULL,
    entrada         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    saida           DATETIME     NULL,
    CONSTRAINT fk_acesso_unidade  FOREIGN KEY (unidade_id)  REFERENCES unidade(id),
    CONSTRAINT fk_acesso_reserva  FOREIGN KEY (reserva_id)  REFERENCES reserva(id),
    CONSTRAINT fk_acesso_porteiro FOREIGN KEY (porteiro_id) REFERENCES usuario(id),
    INDEX idx_acesso_abertos (saida)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Trigger: garante no banco as regras de AreaComum.reservar()
-- ---------------------------------------------------------------------
DELIMITER $$
CREATE TRIGGER trg_reserva_regras BEFORE INSERT ON reserva
FOR EACH ROW
BEGIN
    DECLARE v_taxa DECIMAL(10,2);
    DECLARE v_conflitos INT;

    SELECT taxa_pendente INTO v_taxa FROM morador WHERE usuario_id = NEW.morador_id;
    IF v_taxa > 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Morador inadimplente nao pode reservar areas comuns.';
    END IF;

    IF NEW.status <> 'CANCELADA' THEN
        SELECT COUNT(*) INTO v_conflitos FROM reserva
         WHERE area_comum_id = NEW.area_comum_id
           AND status <> 'CANCELADA'
           AND inicio < NEW.fim AND NEW.inicio < fim;
        IF v_conflitos > 0 THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Area comum ja reservada nesse periodo.';
        END IF;
    END IF;
END$$
DELIMITER ;

-- ---------------------------------------------------------------------
-- Views para relatórios
-- ---------------------------------------------------------------------
CREATE VIEW vw_reservas_detalhadas AS
SELECT r.id, u.nome AS morador, un.numero AS unidade, a.nome AS area_comum,
       r.inicio, r.fim, r.numero_convidados, r.status
  FROM reserva r
  JOIN usuario u    ON u.id = r.morador_id
  JOIN morador m    ON m.usuario_id = r.morador_id
  JOIN unidade un   ON un.id = m.unidade_id
  JOIN area_comum a ON a.id = r.area_comum_id;

CREATE VIEW vw_moradores_inadimplentes AS
SELECT u.id, u.nome, u.email, un.numero AS unidade, m.taxa_pendente
  FROM morador m
  JOIN usuario u  ON u.id = m.usuario_id
  JOIN unidade un ON un.id = m.unidade_id
 WHERE m.taxa_pendente > 0;

-- ---------------------------------------------------------------------
-- Dados iniciais (senha de TODOS os usuários de exemplo: Senha@123)
-- ---------------------------------------------------------------------
INSERT INTO unidade (numero) VALUES ('101'), ('102'), ('201');

INSERT INTO area_comum (nome, capacidade, descricao) VALUES
 ('Salão de Festas',  50, 'Salão com cozinha e banheiros'),
 ('Churrasqueira',    20, 'Área gourmet com churrasqueira'),
 ('Quadra Esportiva', 30, 'Quadra poliesportiva');

INSERT INTO usuario (nome, cpf, email, senha_hash, perfil, ativo) VALUES
 ('Carlos Síndico', '000.000.000-00', 'sindico@condo.com',  '$2a$10$7XUq1SlFPcXVw.jj8QsW/OrkkcdfHxUBXFafaUKaxKvE0TYaqz5Bq', 'SINDICO',  1),
 ('Pedro Porteiro', '999.999.999-99', 'porteiro@condo.com', '$2a$10$7XUq1SlFPcXVw.jj8QsW/OrkkcdfHxUBXFafaUKaxKvE0TYaqz5Bq', 'PORTEIRO', 1),
 ('João Silva',     '111.111.111-11', 'joao@condo.com',     '$2a$10$7XUq1SlFPcXVw.jj8QsW/OrkkcdfHxUBXFafaUKaxKvE0TYaqz5Bq', 'MORADOR',  1),
 ('Maria Souza',    '222.222.222-22', 'maria@condo.com',    '$2a$10$7XUq1SlFPcXVw.jj8QsW/OrkkcdfHxUBXFafaUKaxKvE0TYaqz5Bq', 'MORADOR',  1);

INSERT INTO morador (usuario_id, unidade_id, taxa_pendente) VALUES
 ((SELECT id FROM usuario WHERE email='joao@condo.com'),  (SELECT id FROM unidade WHERE numero='101'),   0.00),
 ((SELECT id FROM usuario WHERE email='maria@condo.com'), (SELECT id FROM unidade WHERE numero='102'), 150.00);
