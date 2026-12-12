ALTER TABLE tb_anuncios DROP CONSTRAINT fk_anuncios_prestador;
DROP INDEX ix_anuncios_prestador;

ALTER TABLE tb_prestadores DROP CONSTRAINT pk_prestadores;
ALTER TABLE tb_prestadores DROP CONSTRAINT uk_prestadores_usuario;
ALTER TABLE tb_prestadores DROP CONSTRAINT fk_prestadores_usuario;
ALTER TABLE tb_prestadores DROP CONSTRAINT ck_prestadores_tipo;

ALTER TABLE tb_usuarios DROP CONSTRAINT ck_usuarios_perfil;
UPDATE tb_usuarios SET perfil = 'ANFITRIAO' WHERE perfil = 'PRESTADOR';

ALTER TABLE tb_prestadores RENAME TO tb_anfitrioes;
ALTER TABLE tb_anfitrioes RENAME COLUMN id_prestador TO id_anfitriao;
ALTER TABLE tb_anuncios RENAME COLUMN id_prestador TO id_anfitriao;

ALTER TABLE tb_anfitrioes
    ADD CONSTRAINT pk_anfitrioes PRIMARY KEY (id_anfitriao);
ALTER TABLE tb_anfitrioes
    ADD CONSTRAINT uk_anfitrioes_usuario UNIQUE (id_usuario);
ALTER TABLE tb_anfitrioes
    ADD CONSTRAINT fk_anfitrioes_usuario FOREIGN KEY (id_usuario) REFERENCES tb_usuarios (id_usuario);
ALTER TABLE tb_anfitrioes
    ADD CONSTRAINT ck_anfitrioes_tipo CHECK (tipo IN (
        'HOTEL',
        'CRECHE',
        'PET_SITTER'
    ));

ALTER TABLE tb_usuarios
    ADD CONSTRAINT ck_usuarios_perfil CHECK (perfil IN ('ADMIN', 'TUTOR', 'ANFITRIAO'));

ALTER TABLE tb_anuncios
    ADD CONSTRAINT fk_anuncios_anfitriao
        FOREIGN KEY (id_anfitriao) REFERENCES tb_anfitrioes (id_anfitriao);

CREATE INDEX ix_anuncios_anfitriao ON tb_anuncios (id_anfitriao);
